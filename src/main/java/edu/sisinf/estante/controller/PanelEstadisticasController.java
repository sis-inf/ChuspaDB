package edu.sisinf.chuspadb.controller;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Controller del panel de estadísticas de la sesión actual.
 * Muestra: total de queries, exitosas, fallidas,
 * tiempo promedio de ejecución y máximo de filas retornadas.
 * Los valores se actualizan cada vez que se llama a {@link #actualizar()}.
 */
public class PanelEstadisticasController {
    private static final Logger logger = LoggerFactory.getLogger(PanelEstadisticasController.class);

    private static final ExecutorService ESTADISTICAS_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread hilo = new Thread(runnable, "chuspadb-estadisticas-worker");
        hilo.setDaemon(true);
        return hilo;
    });

    private record ResumenEstadisticas(
            int total,
            int exitosas,
            int fallidas,
            long promedioMs,
            int maxFilas) {}

    @FXML private Label labelTotalQueries;
    @FXML private Label labelExitosas;
    @FXML private Label labelFallidas;
    @FXML private Label labelTiempoPromedio;
    @FXML private Label labelMaxFilas;

    /** Historial de resultados de queries de la sesión actual. */
    private final List<ResultadoQuery> historial = new CopyOnWriteArrayList<>();
    private final AtomicLong generacionEstado = new AtomicLong(0);

    /**
     * Agrega un resultado al historial de la sesión
     * y actualiza las estadísticas en pantalla.
     *
     * @param resultado resultado de la query ejecutada.
     */
    public void agregarResultado(ResultadoQuery resultado) {
        if (resultado == null) {
            logger.warn("Se omitió PanelEstadisticasController.agregarResultado porque el resultado es nulo.");
            return;
        }
        try {
            historial.add(resultado);
            actualizar();
        } catch (Exception ex) {
            manejarExcepcionSql("al agregar resultado de consulta", ex);
        }
    }

        public void registrarFalloSql(Throwable error, long tiempoMs) {
        if (error == null) {
            logger.warn("registrarFalloSql invocada con excepción nula.");
            return;
        }
        String detalle = manejarExcepcionSql("durante ejecución SQL", error);
        try {
            ResultadoQuery resultadoError = ResultadoQuery.deError(detalle, Math.max(0L, tiempoMs));
            agregarResultado(resultadoError);
        } catch (Exception ex) {
            logger.error("No se pudo construir ResultadoQuery de error en PanelEstadisticasController.", ex);
        }
    }

    public void actualizar() {
        final long generacionActual = generacionEstado.incrementAndGet();
        final List<ResultadoQuery> instantanea = List.copyOf(historial);

        CompletableFuture.supplyAsync(() -> calcularResumen(instantanea), ESTADISTICAS_EXECUTOR)
                .whenComplete((resumen, ex) -> {
                    if (ex != null) {
                        manejarExcepcionSql("al calcular estadísticas de sesión", ex);
                        return;
                    }
                    if (generacionActual != generacionEstado.get()) {
                        logger.debug("Se descartó actualización asíncrona obsoleta (generación {} != {}).",
                                generacionActual, generacionEstado.get());
                        return;
                    }
                    aplicarResumenEnUI(resumen, generacionActual);
                });
    }

    public void limpiar() {
        final long generacionLimpia = generacionEstado.incrementAndGet();
        historial.clear();
        aplicarResumenEnUI(new ResumenEstadisticas(0, 0, 0, 0L, 0), generacionLimpia);
    }

    private ResumenEstadisticas calcularResumen(List<ResultadoQuery> registros) {
        int total = 0;
        int exitosas = 0;
        int fallidas = 0;
        long sumaMs = 0;
        int maxFilas = 0;

        for (ResultadoQuery r : registros) {
            if (r == null) {
                continue;
            }
            total++;
            if (r.getTipo() == ResultadoQuery.Tipo.ERROR) {
                fallidas++;
            } else {
                exitosas++;
            }

            sumaMs += Math.max(0L, r.getTiempoMs());

            int filas = r.getTipo() == ResultadoQuery.Tipo.LECTURA
                    ? r.getTotalFilas()
                    : r.getFilasAfectadas();

            if (filas > maxFilas) {
                maxFilas = filas;
            }
        }

        long promedio = total > 0 ? sumaMs / total : 0;
        return new ResumenEstadisticas(total, exitosas, fallidas, promedio, maxFilas);
    }

    private void aplicarResumenEnUI(ResumenEstadisticas resumen, long generacionEsperada) {
        ejecutarEnHiloUI(() -> {
            if (generacionEsperada != generacionEstado.get()) {
                return;
            }
            if (labelTotalQueries != null) {
                labelTotalQueries.setText(String.valueOf(resumen.total()));
            }
            if (labelExitosas != null) {
                labelExitosas.setText(String.valueOf(resumen.exitosas()));
            }
            if (labelFallidas != null) {
                labelFallidas.setText(String.valueOf(resumen.fallidas()));
            }
            if (labelTiempoPromedio != null) {
                labelTiempoPromedio.setText(resumen.promedioMs() + " ms");
            }
            if (labelMaxFilas != null) {
                labelMaxFilas.setText(String.valueOf(resumen.maxFilas()));
            }
        });
    }

    private String manejarExcepcionSql(String contexto, Throwable error) {
        Throwable raiz = extraerCausaRaiz(error);
        SQLException sqlAnidada = buscarSqlException(error);
        String infoSql = formatearDetallesSql(sqlAnidada);

        if (error instanceof ErrorQuery || raiz instanceof ErrorQuery) {
            logger.error("ErrorQuery {}{} en PanelEstadisticasController: {}",
                    contexto, infoSql, raiz.getMessage(), error);
            return "Error SQL" + infoSql + ": " + obtenerMensaje(raiz);
        }
        if (error instanceof ErrorConexion || raiz instanceof ErrorConexion) {
            logger.error("ErrorConexion {}{} en PanelEstadisticasController: {}",
                    contexto, infoSql, raiz.getMessage(), error);
            return "Error de conexión" + infoSql + ": " + obtenerMensaje(raiz);
        }
        if (sqlAnidada != null) {
            logger.error("SQLException {}{} en PanelEstadisticasController: {}",
                    contexto, infoSql, sqlAnidada.getMessage(), sqlAnidada);
            return "Error SQL" + infoSql + ": " + obtenerMensaje(sqlAnidada);
        }
        logger.error("Error inesperado {} en PanelEstadisticasController.", contexto, error);
        return "Error" + infoSql + ": " + obtenerMensaje(raiz);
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
        if (e == null) {
            return "Error desconocido.";
        }
        if (e.getMessage() != null && !e.getMessage().isBlank()) {
            return e.getMessage();
        }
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
}
