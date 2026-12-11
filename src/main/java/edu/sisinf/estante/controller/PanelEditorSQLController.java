package edu.sisinf.chuspadb.controller;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import edu.sisinf.chuspadb.servicio.EjecutorQueryAsync;
import edu.sisinf.chuspadb.util.SqlValidator;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Controller del panel editor SQL con resaltado de sintaxis y ejecución asíncrona.
 * Usa RichTextFX CodeArea para resaltado SQL y EjecutorQueryAsync para no bloquear la UI.
 */
public class PanelEditorSQLController {
    private static final Logger logger = LoggerFactory.getLogger(PanelEditorSQLController.class);

    private static final ExecutorService EDITOR_SQL_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread hilo = new Thread(runnable, "chuspadb-editor-sql-worker");
        hilo.setDaemon(true);
        return hilo;
    });

    private static final String[] KEYWORDS = {
        "SELECT", "FROM", "WHERE", "JOIN", "ON", "GROUP BY", "ORDER BY",
        "HAVING", "INSERT", "UPDATE", "DELETE", "INTO", "VALUES", "SET",
        "CREATE", "DROP", "ALTER", "TABLE", "INDEX", "VIEW", "AND", "OR",
        "NOT", "NULL", "AS", "DISTINCT", "LIMIT", "OFFSET", "INNER",
        "LEFT", "RIGHT", "OUTER", "FULL", "CROSS", "UNION", "ALL"
    };

    private static final Pattern PATRON = Pattern.compile(
        "(?<KEYWORD>\\b(" + String.join("|", KEYWORDS) + ")\\b)"
        + "|(?<STRING>'[^']*')"
        + "|(?<COMMENT>--[^\n]*)",
        Pattern.CASE_INSENSITIVE
    );

    @FXML private Button btnEjecutar;
    @FXML private Button btnLimpiar;
    @FXML private Label labelConexionActiva;
    @FXML private Label placeholderSQL;
    @FXML private CodeArea areaSQL;
    @FXML private ProgressIndicator spinnerEjecucion;

    private Consumer<String> onEjecutar;
    private Consumer<ResultadoQuery> onResultado;
    private Consumer<Throwable> onError;

    /**
     * Inicializa el controller conectando los botones y el resaltado de sintaxis.
     */
    @FXML
    public void initialize() {
        if (btnLimpiar != null) {
            btnLimpiar.setOnAction(e -> {
                if (areaSQL != null) {
                    areaSQL.clear();
                }
            });
        }
        if (btnEjecutar != null) {
            btnEjecutar.setOnAction(e -> disparar());
        }

        if (spinnerEjecucion != null) {
            spinnerEjecucion.setVisible(false);
        }

        if (areaSQL != null) {
            if (placeholderSQL != null) {
                placeholderSQL.setVisible(areaSQL.getText().isEmpty());
                areaSQL.textProperty().addListener((obs, oldText, newText) ->
                    placeholderSQL.setVisible(newText == null || newText.isEmpty())
                );
            }

            areaSQL.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ENTER && event.isControlDown()) {
                    event.consume();
                    disparar();
                }
            });

            areaSQL.textProperty().addListener((obs, oldText, newText) ->
                areaSQL.setStyleSpans(0, calcularResaltado(newText != null ? newText : ""))
            );

            URL cssUrl = getClass().getResource("/css/chuspadb.css");
            if (cssUrl != null) {
                areaSQL.getStylesheets().add(cssUrl.toExternalForm());
            } else {
                logger.warn("No se encontró la hoja de estilos /css/chuspadb.css en PanelEditorSQLController.");
            }
        }
    }

    private StyleSpans<Collection<String>> calcularResaltado(String texto) {
        Matcher matcher = PATRON.matcher(texto);
        StyleSpansBuilder<Collection<String>> builder = new StyleSpansBuilder<>();
        int ultimo = 0;

        while (matcher.find()) {
            String estilo =
                matcher.group("KEYWORD") != null ? "keyword" :
                matcher.group("STRING")  != null ? "string"  :
                "comment";

            builder.add(Collections.emptyList(), matcher.start() - ultimo);
            builder.add(Collections.singleton(estilo), matcher.end() - matcher.start());
            ultimo = matcher.end();
        }

        builder.add(Collections.emptyList(), texto.length() - ultimo);
        return builder.create();
    }

    /**
     * Registra el callback que se invoca al ejecutar una query (modo sincrónico legacy).
     */
    public void setOnEjecutar(Consumer<String> callback) {
        this.onEjecutar = callback;
    }

    /**
     * Registra el callback invocado cuando la query termina exitosamente (modo async).
     */
    public void setOnResultado(Consumer<ResultadoQuery> callback) {
        this.onResultado = callback;
    }

    /**
     * Registra el callback invocado cuando la query falla (modo async).
     */
    public void setOnError(Consumer<Throwable> callback) {
        this.onError = callback;
    }

    /**
     * Actualiza el label de conexión activa.
     */
    public void setConexionActiva(String descripcion) {
        ejecutarEnHiloUI(() -> {
            if (labelConexionActiva != null) {
                labelConexionActiva.setText(descripcion != null ? descripcion : "Sin conexión");
            }
        });
    }

    /**
     * Devuelve el texto actual del editor SQL.
     */
    public String getTextoSQL() {
        return areaSQL != null ? areaSQL.getText() : "";
    }

    /**
     * Dispara la ejecución mostrando el spinner y deshabilitando el botón.
     */
    private void disparar() {
        String texto = getTextoSQL();
        if (texto == null || texto.isBlank()) return;

        if (SqlValidator.esDestructiva(texto)) {
            boolean confirmar = DialogoConfirmacionDML.confirmar(texto);
            if (!confirmar) return;
        }

        if (onEjecutar == null) {
            logger.warn("Se intentó ejecutar una consulta SQL sin handler onEjecutar configurado.");
            return;
        }

        // Mostrar spinner y deshabilitar botón
        mostrarSpinner();
        if (onResultado != null) {
            // Modo asíncrono — el caller conectó setOnResultado
            try {
                onEjecutar.accept(texto);
            } catch (Exception ex) {
                manejarFalloEjecucionSql(ex);
                ocultarSpinner();
            }
        } else {
            // Modo legado síncrono despachado fuera del hilo de JavaFX para evitar bloqueos de UI
            final Consumer<String> ejecutor = onEjecutar;
            CompletableFuture.runAsync(() -> ejecutor.accept(texto), EDITOR_SQL_EXECUTOR)
                    .whenComplete((ok, ex) -> {
                        if (ex != null) {
                            Throwable causa = extraerCausaReal(ex);
                            manejarFalloEjecucionSql(causa);
                        }
                        ocultarSpinner();
                    });
        }
    }

    private void manejarFalloEjecucionSql(Throwable error) {
        if (error instanceof ErrorQuery) {
            logger.error("ErrorQuery al ejecutar consulta en PanelEditorSQLController: {}", error.getMessage(), error);
        } else if (error instanceof ErrorConexion) {
            logger.error("ErrorConexion al ejecutar consulta en PanelEditorSQLController: {}", error.getMessage(), error);
            setConexionActiva("Error de conexión BD: " + obtenerMensaje(error));
        } else if (error instanceof SQLException sqlEx) {
            logger.error("SQLException en PanelEditorSQLController [SQLState={}, ErrorCode={}]: {}",
                    sqlEx.getSQLState(), sqlEx.getErrorCode(), sqlEx.getMessage(), sqlEx);
        } else {
            logger.error("Error inesperado al ejecutar consulta SQL en PanelEditorSQLController.", error);
        }

        if (onError != null) {
            final Consumer<Throwable> receptorError = onError;
            ejecutarEnHiloUI(() -> receptorError.accept(error));
        }
    }

    private Throwable extraerCausaReal(Throwable error) {
        Throwable actual = error;
        while (actual != null && actual.getCause() != null && actual.getCause() != actual
                && !(actual instanceof ErrorQuery)
                && !(actual instanceof ErrorConexion)
                && !(actual instanceof SQLException)) {
            actual = actual.getCause();
        }
        return actual != null ? actual : error;
    }

    private String obtenerMensaje(Throwable e) {
        if (e == null) return "Error desconocido.";
        if (e.getMessage() != null && !e.getMessage().isBlank()) return e.getMessage();
        return e.getClass().getSimpleName();
    }

    private void mostrarSpinner() {
        ejecutarEnHiloUI(() -> {
            if (spinnerEjecucion != null) {
                spinnerEjecucion.setVisible(true);
            }
            if (btnEjecutar != null) {
                btnEjecutar.setDisable(true);
            }
        });
    }

    /**
     * Oculta el spinner y rehabilita el botón Ejecutar.
     * Debe llamarse desde el hilo de la UI al finalizar la ejecución.
     */
    public void ocultarSpinner() {
        ejecutarEnHiloUI(() -> {
            if (spinnerEjecucion != null) {
                spinnerEjecucion.setVisible(false);
            }
            if (btnEjecutar != null) {
                btnEjecutar.setDisable(false);
            }
        });
    }

    private void ejecutarEnHiloUI(Runnable accion) {
        try {
            if (Platform.isFxApplicationThread()) {
                accion.run();
            } else {
                Platform.runLater(accion);
            }
        } catch (IllegalStateException e) {
            logger.debug("Toolkit JavaFX no inicializado; ejecutando actualización directa.");
            accion.run();
        }
    }
}
