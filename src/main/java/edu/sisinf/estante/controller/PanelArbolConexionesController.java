package edu.sisinf.chuspadb.controller;

import java.util.Locale;
import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.modelo.Conexion;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import edu.sisinf.chuspadb.modelo.Esquema;
/**
 * Controller del panel izquierdo de ChuspaDB.
 */
public class PanelArbolConexionesController {
    private static final Logger logger = LoggerFactory.getLogger(PanelArbolConexionesController.class);
    private static final ExecutorService ARBOL_CONEXIONES_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread hilo = new Thread(runnable, "chuspadb-arbol-conexiones-worker");
        hilo.setDaemon(true);
        return hilo;
    });

    @FXML private Button btnNuevaConexion;
    @FXML private Button btnRefrescar;
    @FXML private Button btnEliminar;
    @FXML private TextField txtBusqueda;
    @FXML private TreeView<Object> arbol;

    private BiConsumer<Conexion, TreeItem<Object>> onConexionDoubleClick = null;
    private Consumer<String> onTablaClick = null;

    private final Map<TreeItem<Object>, List<TreeItem<Object>>> hijosOriginales =
            new IdentityHashMap<>();

    @FXML
    public void initialize() {
        TreeItem<Object> raiz = new TreeItem<>("Conexiones");
        raiz.setExpanded(true);
        if (arbol != null) {
            arbol.setRoot(raiz);

            arbol.setOnMouseClicked(event -> {
                TreeItem<Object> seleccionado =
                        arbol.getSelectionModel().getSelectedItem();

                if (seleccionado != null
                        && seleccionado.getValue() instanceof String valor
                        && arbol.getTreeItemLevel(seleccionado) == 3) {
                    if (onTablaClick != null) {
                        final Consumer<String> accionTabla = onTablaClick;
                        CompletableFuture.runAsync(() -> accionTabla.accept(valor), ARBOL_CONEXIONES_EXECUTOR)
                                .exceptionally(ex -> {
                                    manejarErrorBaseDatos("al seleccionar tabla '" + valor + "'", ex, seleccionado);
                                    return null;
                                });
                    }
                }

                if (event.getClickCount() == 2) {
                    if (seleccionado != null
                            && seleccionado.getValue() instanceof Conexion conexion) {
                        if (onConexionDoubleClick != null) {
                            final BiConsumer<Conexion, TreeItem<Object>> accionConexion = onConexionDoubleClick;
                            ejecutarEnHiloUI(() -> {
                                hijosOriginales.remove(seleccionado);
                                seleccionado.getChildren().setAll(new TreeItem<>("(conectando...)"));
                                seleccionado.setExpanded(true);
                            });
                            CompletableFuture.runAsync(() -> accionConexion.accept(conexion, seleccionado), ARBOL_CONEXIONES_EXECUTOR)
                                    .exceptionally(ex -> {
                                        manejarErrorBaseDatos("al abrir conexión '" + conexion + "'", ex, seleccionado);
                                        return null;
                                    });
                        }
                    }
                }
            });
        }

        if (txtBusqueda != null) {
            txtBusqueda.textProperty().addListener(
                (javafx.beans.value.ObservableValue<? extends String> obs,
                 String viejo, String nuevo) -> filtrarArbol(nuevo)
            );
        }
    }

    public void cargarConexiones(List<Conexion> lista) {
        if (lista == null) return;
        ejecutarEnHiloUI(() -> {
            TreeItem<Object> raiz = arbol.getRoot();
            if (raiz == null) {
                raiz = new TreeItem<>("Conexiones");
                raiz.setExpanded(true);
                arbol.setRoot(raiz);
            }
            hijosOriginales.clear();
            raiz.getChildren().clear();
            for (Conexion conexion : lista) {
                if (conexion == null) continue;
                TreeItem<Object> item = new TreeItem<>(conexion);
                item.getChildren().add(new TreeItem<>("(cargando...)"));
                raiz.getChildren().add(item);
            }
            String filtroActual = (txtBusqueda != null) ? txtBusqueda.getText() : null;
            filtrarArbol(filtroActual);
        });
    }

    public void cargarHijosAsincrono(
            TreeItem<Object> nodoPadre,
            Callable<List<Object>> proveedorHijos) {
        if (nodoPadre == null || proveedorHijos == null) {
            logger.warn("cargarHijosAsincrono invocada con nodoPadre o proveedorHijos nulo.");
            return;
        }

        ejecutarEnHiloUI(() -> {
            hijosOriginales.remove(nodoPadre);
            nodoPadre.getChildren().setAll(new TreeItem<>("(cargando...)"));
            nodoPadre.setExpanded(true);
        });

        CompletableFuture.supplyAsync(() -> {
            try {
                List<Object> resultados = proveedorHijos.call();
                return resultados != null ? resultados : Collections.emptyList();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, ARBOL_CONEXIONES_EXECUTOR).whenComplete((elementos, ex) -> {
            if (ex != null) {
                Throwable causa = extraerCausaRaiz(ex);
                manejarErrorBaseDatos("al expandir nodo '" + nodoPadre.getValue() + "'", causa, nodoPadre);
                return;
            }

            ejecutarEnHiloUI(() -> {
                hijosOriginales.remove(nodoPadre);
                nodoPadre.getChildren().clear();
                if (elementos.isEmpty()) {
                    nodoPadre.getChildren().add(new TreeItem<>("(sin elementos)"));
                } else {
                    for (Object elemento : elementos) {
                        if (elemento != null) {
                            nodoPadre.getChildren().add(new TreeItem<>(elemento));
                        }
                    }
                }
                if (txtBusqueda != null && txtBusqueda.getText() != null && !txtBusqueda.getText().isBlank()) {
                    filtrarArbol(txtBusqueda.getText());
                }
            });
        });
    }

    private void filtrarArbol(String filtro) {
        if (arbol == null || arbol.getRoot() == null) return;
        TreeItem<Object> raiz = arbol.getRoot();
        restaurarHijos(raiz);

        if (filtro == null || filtro.isBlank()) return;
        filtrarHijos(raiz, filtro.toLowerCase(Locale.ROOT).trim());
    }

    private boolean filtrarHijos(TreeItem<Object> item, String termino) {
        List<TreeItem<Object>> hijos = new ArrayList<>(item.getChildren());
        List<TreeItem<Object>> visibles = new ArrayList<>();
        for (TreeItem<Object> hijo : hijos) {
            if (coincide(hijo, termino)) {
                visibles.add(hijo);
            } else if (filtrarHijos(hijo, termino)) {
                hijo.setExpanded(true);
                visibles.add(hijo);
            }
        }
        if (visibles.size() < hijos.size()) {
            hijosOriginales.put(item, hijos);
            item.getChildren().setAll(visibles);
        }
        return !visibles.isEmpty();
    }

    private void restaurarHijos(TreeItem<Object> item) {
        List<TreeItem<Object>> hijos = hijosOriginales.remove(item);
        if (hijos != null && hijos.containsAll(item.getChildren())) {
            item.getChildren().setAll(hijos);
        }
        for (TreeItem<Object> hijo : item.getChildren()) {
            restaurarHijos(hijo);
        }
    }

    private boolean coincide(TreeItem<Object> item, String termino) {
        Object valor = item.getValue();
        return valor != null && valor.toString().toLowerCase(Locale.ROOT).contains(termino);
    }

    private void manejarErrorBaseDatos(String contexto, Throwable error, TreeItem<Object> nodoAfectado) {
        Throwable raiz = extraerCausaRaiz(error);
        SQLException sqlAnidada = buscarSqlException(error);
        String infoSql = formatearDetallesSql(sqlAnidada);
        String estadoNodo;

        if (error instanceof ErrorQuery || raiz instanceof ErrorQuery) {
            logger.error("ErrorQuery {}{} en PanelArbolConexionesController: {}",
                    contexto, infoSql, raiz.getMessage(), error);
            estadoNodo = "(Error SQL" + infoSql + ": " + obtenerMensaje(raiz) + ")";
        } else if (error instanceof ErrorConexion || raiz instanceof ErrorConexion) {
            logger.error("ErrorConexion {}{} en PanelArbolConexionesController: {}",
                    contexto, infoSql, raiz.getMessage(), error);
            estadoNodo = "(Error de conexión" + infoSql + ": " + obtenerMensaje(raiz) + ")";
        } else if (sqlAnidada != null) {
            logger.error("SQLException {}{}: {}",
                    contexto, infoSql, sqlAnidada.getMessage(), sqlAnidada);
            estadoNodo = "(Error SQL" + infoSql + ": " + obtenerMensaje(sqlAnidada) + ")";
        } else {
            logger.error("Error inesperado {} en PanelArbolConexionesController.", contexto, error);
            estadoNodo = "(Error: " + obtenerMensaje(raiz) + ")";
        }

        if (nodoAfectado != null) {
            final String mensajeFinal = estadoNodo;
            ejecutarEnHiloUI(() -> {
                hijosOriginales.remove(nodoAfectado);
                nodoAfectado.getChildren().setAll(new TreeItem<>(mensajeFinal));
            });
        }
    }

    private SQLException buscarSqlException(Throwable error) {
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

    private String formatearDetallesSql(SQLException sqlEx) {
        if (sqlEx == null) {
            return "";
        }
        String sqlState = (sqlEx.getSQLState() != null && !sqlEx.getSQLState().isBlank())
                ? sqlEx.getSQLState()
                : "N/A";
        return " [SQLState=" + sqlState + ", ErrorCode=" + sqlEx.getErrorCode() + "]";
    }

    private Throwable extraerCausaRaiz(Throwable error) {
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

    public void setOnConexionDoubleClick(BiConsumer<Conexion, TreeItem<Object>> callback) {
        this.onConexionDoubleClick = callback;
    }

    // Nivel 3 = tabla (raiz 0 > conexion 1 > esquema 2 > tabla 3). Sin consumidor:
    // App.java carga los nodos de tabla al abrir la conexion.
    public void setOnTablaClick(Consumer<String> callback) {
        this.onTablaClick = callback;
    }

    public void mostrarEsquemas(
            TreeItem<Object> nodo, List<Esquema> esquemas) {
        ejecutarEnHiloUI(() -> {
            hijosOriginales.remove(nodo);
            nodo.getChildren().clear();

            for (Esquema esquema : esquemas) {
                TreeItem<Object> itemEsquema =
                        new TreeItem<>(esquema.getNombre());

                for (var tabla : esquema.getTablas()) {
                    itemEsquema.getChildren().add(
                            new TreeItem<>(tabla.getNombre()));
                }

                nodo.getChildren().add(itemEsquema);
                itemEsquema.setExpanded(true);
            }

            nodo.setExpanded(true);

            if (txtBusqueda != null) {
                filtrarArbol(txtBusqueda.getText());
            }
        });
    }

    public TreeItem<Object> getNodoSeleccionado() {
        return arbol.getSelectionModel().getSelectedItem();
    }

    public Button getBotonNuevaConexion() { return btnNuevaConexion; }
    public Button getBotonRefrescar()     { return btnRefrescar; }
    public Button getBotonEliminar()      { return btnEliminar; }
}
