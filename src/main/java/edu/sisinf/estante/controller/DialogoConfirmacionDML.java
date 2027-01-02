package edu.sisinf.chuspadb.controller;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.util.SqlValidator;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Diálogo de confirmación para queries DML y DDL.
 * Muestra el SQL que se va a ejecutar y pide confirmación
 * explícita al usuario antes de proceder.
 */
public class DialogoConfirmacionDML {
    private static final Logger logger = LoggerFactory.getLogger(DialogoConfirmacionDML.class);
    private record DialogoConfigurado(Alert alert, ButtonType botonConfirmarSinWhere) {}

    public static boolean confirmar(String sql) {
        if (sql == null || sql.isBlank()) {
            logger.warn("Se omitió DialogoConfirmacionDML.confirmar porque la sentencia SQL es nula o vacía.");
            return false;
        }

        try {
            if (Platform.isFxApplicationThread()) {
                return mostrarDialogoModalEnHiloUI(sql);
            }

            CompletableFuture<Boolean> futuro = new CompletableFuture<>();
            Platform.runLater(() -> {
                try {
                    futuro.complete(mostrarDialogoModalEnHiloUI(sql));
                } catch (Throwable t) {
                    futuro.completeExceptionally(t);
                }
            });
            return futuro.get(5, TimeUnit.MINUTES);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            logger.warn("Espera de confirmación DML interrumpida en DialogoConfirmacionDML.", ie);
            return false;
        } catch (TimeoutException te) {
            logger.warn("Tiempo de espera agotado para confirmación DML en DialogoConfirmacionDML.", te);
            return false;
        } catch (ExecutionException ee) {
            Throwable causa = (ee.getCause() != null) ? ee.getCause() : ee;
            manejarExcepcionSql(causa);
            return false;
        } catch (IllegalStateException ise) {
            logger.debug("Toolkit JavaFX no inicializado al invocar DialogoConfirmacionDML.confirmar: {}", ise.getMessage());
            return false;
        } catch (Exception ex) {
            manejarExcepcionSql(ex);
            return false;
        }
    }

    public static void confirmarAsincrono(String sql, Consumer<Boolean> alConfirmar) {
        if (alConfirmar == null) {
            logger.warn("confirmarAsincrono invocada con callback nulo.");
            return;
        }
        if (sql == null || sql.isBlank()) {
            logger.warn("confirmarAsincrono invocada con SQL nulo o vacío.");
            alConfirmar.accept(false);
            return;
        }

        Runnable mostrarNoBloqueante = () -> {
            try {
                DialogoConfigurado config = construirDialogo(sql);
                Alert alert = config.alert();
                ButtonType confirmarSinWhere = config.botonConfirmarSinWhere();
                AtomicBoolean notificado = new AtomicBoolean(false);

                alert.setOnHidden(event -> {
                    if (notificado.compareAndSet(false, true)) {
                        ButtonType resultado = alert.getResult();
                        boolean confirmado = (resultado == ButtonType.OK || resultado == confirmarSinWhere);
                        alConfirmar.accept(confirmado);
                    }
                });

                alert.show();
            } catch (Exception ex) {
                manejarExcepcionSql(ex);
                alConfirmar.accept(false);
            }
        };

        try {
            if (Platform.isFxApplicationThread()) {
                mostrarNoBloqueante.run();
            } else {
                Platform.runLater(mostrarNoBloqueante);
            }
        } catch (IllegalStateException ise) {
            logger.debug("Toolkit JavaFX no inicializado en confirmarAsincrono: {}", ise.getMessage());
            alConfirmar.accept(false);
        }
    }

    private static boolean mostrarDialogoModalEnHiloUI(String sql) {
        try {
            DialogoConfigurado config = construirDialogo(sql);
            Alert alert = config.alert();
            ButtonType confirmarSinWhere = config.botonConfirmarSinWhere();

            return alert.showAndWait()
                    .filter(response -> response == ButtonType.OK || response == confirmarSinWhere)
                    .isPresent();
        } catch (Exception ex) {
            manejarExcepcionSql(ex);
            return false;
        }
    }

    private static DialogoConfigurado construirDialogo(String sql) {
        SqlValidator.TipoQuery tipo = SqlValidator.tipo(sql);
        boolean esDestructiva = SqlValidator.esDestructiva(sql);

        Alert.AlertType alertType = esDestructiva
                ? Alert.AlertType.WARNING
                : Alert.AlertType.CONFIRMATION;

        Alert alert = new Alert(alertType);
        alert.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Confirmar ejecución");

        if (esDestructiva) {
            alert.setHeaderText(
                "Esta consulta (" + tipo.name() + ") puede ser destructiva. ¿Continuar?"
            );
        } else {
            alert.setHeaderText(
                "Confirmar ejecución de " + tipo.name()
            );
        }

        Label label = new Label("Vas a ejecutar la siguiente consulta:");

        TextArea textArea = new TextArea(sql);
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefRowCount(6);

        VBox vbox = new VBox(8, label, textArea);
        alert.getDialogPane().setContent(vbox);

        ButtonType confirmarSinWhere = new ButtonType(
                "Ejecutar sin WHERE", ButtonBar.ButtonData.OK_DONE);
        if (esDmlSinWhere(sql, tipo)) {
            alert.setAlertType(Alert.AlertType.ERROR);
            alert.setHeaderText(
                "PELIGRO: " + tipo.name() + " sin WHERE afectará TODAS las filas de la tabla."
            );

            Label advertencia = new Label(
                "Esta sentencia no tiene clausula WHERE y puede provocar pérdida masiva de datos.\n"
                + "Presiona 'Ejecutar sin WHERE' solo si estás seguro."
            );
            advertencia.setWrapText(true);
            advertencia.setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
            vbox.getChildren().add(0, advertencia);

            alert.getButtonTypes().setAll(confirmarSinWhere, ButtonType.CANCEL);
            Button botonConfirmar = (Button) alert.getDialogPane().lookupButton(confirmarSinWhere);
            if (botonConfirmar != null) {
                botonConfirmar.setDefaultButton(false);
                botonConfirmar.setStyle("-fx-base: #c62828; -fx-text-fill: white;");
            }
            Button botonCancelar = (Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL);
            if (botonCancelar != null) {
                botonCancelar.setDefaultButton(true);
            }
        }

        return new DialogoConfigurado(alert, confirmarSinWhere);
    }

        private static void manejarExcepcionSql(Throwable error) {
        Throwable raiz = extraerCausaRaiz(error);
        SQLException sqlAnidada = buscarSqlException(error);
        String infoSql = formatearDetallesSql(sqlAnidada);
        String encabezado;
        String detalle;

        if (error instanceof ErrorQuery || raiz instanceof ErrorQuery) {
            logger.error("ErrorQuery capturado en DialogoConfirmacionDML{}: {}", infoSql, error.getMessage(), error);
            encabezado = "Error de validación en consulta SQL" + infoSql;
            detalle = obtenerMensaje(raiz);
        } else if (error instanceof ErrorConexion || raiz instanceof ErrorConexion) {
            logger.error("ErrorConexion capturado en DialogoConfirmacionDML{}: {}", infoSql, error.getMessage(), error);
            encabezado = "Error de conexión a base de datos" + infoSql;
            detalle = obtenerMensaje(raiz);
        } else if (sqlAnidada != null) {
            logger.error("SQLException capturada en DialogoConfirmacionDML{}: {}",
                    infoSql, sqlAnidada.getMessage(), sqlAnidada);
            encabezado = "Error SQL" + infoSql;
            detalle = obtenerMensaje(sqlAnidada);
        } else {
            logger.error("Error inesperado al procesar confirmación DML en DialogoConfirmacionDML.", error);
            encabezado = "Error al validar consulta DML";
            detalle = obtenerMensaje(raiz);
        }

        mostrarAlertaErrorControlada(encabezado, detalle);
    }

    private static SQLException buscarSqlException(Throwable error) {
        Throwable actual = error;
        while (actual != null) {
            if (actual instanceof SQLException sqlEx) {
                return sqlEx;
            }
            if (actual.getCause() == actual) {
                break;
            }
            actual = actual.getCause();
        }
        return null;
    }

    private static String formatearDetallesSql(SQLException sqlEx) {
        if (sqlEx == null) {
            return "";
        }
        String state = (sqlEx.getSQLState() != null && !sqlEx.getSQLState().isBlank())
                ? sqlEx.getSQLState()
                : "N/A";
        return " [SQLState=" + state + ", ErrorCode=" + sqlEx.getErrorCode() + "]";
    }

    private static void mostrarAlertaErrorControlada(String encabezado, String detalle) {
        try {
            if (Platform.isFxApplicationThread()) {
                Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                errorAlert.setTitle("Error - ChuspaDB");
                errorAlert.setHeaderText(encabezado);
                errorAlert.setContentText(detalle);
                errorAlert.show();
            }
        } catch (IllegalStateException ise) {
            logger.debug("Toolkit JavaFX no disponible para mostrar alerta de error: {} - {}", encabezado, detalle);
        }
    }

    private static Throwable extraerCausaRaiz(Throwable error) {
        Throwable actual = error;
        while (actual != null && actual.getCause() != null && actual.getCause() != actual) {
            actual = actual.getCause();
        }
        return actual != null ? actual : error;
    }

    private static String obtenerMensaje(Throwable e) {
        if (e == null) return "Error inesperado.";
        if (e.getMessage() != null && !e.getMessage().isBlank()) return e.getMessage();
        return e.getClass().getSimpleName();
    }

    /**
     * Indica si la sentencia es {@code UPDATE} o {@code DELETE} y no contiene
     * la clausula {@code WHERE}.
     *
     * @param sql  La consulta SQL a revisar.
     * @param tipo El tipo de query ya clasificado.
     * @return {@code true} si es un UPDATE/DELETE sin WHERE.
     */
    static boolean esDmlSinWhere(String sql, SqlValidator.TipoQuery tipo) {
        if (tipo != SqlValidator.TipoQuery.UPDATE && tipo != SqlValidator.TipoQuery.DELETE)
            return false;
        return sql == null || !sql.matches("(?is).*\\bWHERE\\b.*");
    }
}
