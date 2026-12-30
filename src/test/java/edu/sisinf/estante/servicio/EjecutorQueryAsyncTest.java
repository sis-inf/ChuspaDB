package edu.sisinf.chuspadb.servicio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.stubbing.Answer;

import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.dao.IConexionDAO;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import javafx.application.Platform;

/**
 * Pruebas unitarias de {@link EjecutorQueryAsync}.
 *
 * <p>La clase ejecuta la consulta en un hilo de fondo y entrega el resultado mediante
 * callbacks en el hilo de JavaFX. Cada callback se captura en un
 * {@link CompletableFuture} para poder esperar el resultado con un tiempo máximo y
 * hacer aserciones sin depender de pausas fijas. Toda la capa JDBC (DAO, conexión,
 * statement y result set) está simulada con Mockito.</p>
 */
@Timeout(value = 20, unit = TimeUnit.SECONDS)
class EjecutorQueryAsyncTest {

    private static final long TIMEOUT_S = 5;
    private static final String SQL_SELECT = "SELECT id, nombre FROM clientes";

    private IConexionDAO dao;
    private Connection conexionJdbc;
    private Statement statement;
    private ResultSet resultSet;
    private ResultSetMetaData metaData;
    private Conexion conexion;
    private EjecutorQueryAsync ejecutor;

    /** Se cuenta cuando la consulta simulada llega al punto de bloqueo. */
    private CountDownLatch entro;
    /** Se cuenta para dejar continuar a la consulta simulada que está bloqueada. */
    private CountDownLatch liberar;

    /**
     * Agrupa los futuros que reciben los callbacks de una ejecución y registra
     * en qué hilo se invocó cada uno.
     */
    private static final class Capturador {
        final CompletableFuture<ResultadoQuery> exito = new CompletableFuture<>();
        final CompletableFuture<Throwable> error = new CompletableFuture<>();
        volatile boolean exitoEnHiloFx;
        volatile boolean errorEnHiloFx;

        final Consumer<ResultadoQuery> onSuccess = resultado -> {
            exitoEnHiloFx = Platform.isFxApplicationThread();
            exito.complete(resultado);
        };

        final Consumer<Throwable> onError = error -> {
            errorEnHiloFx = Platform.isFxApplicationThread();
            this.error.complete(error);
        };
    }

    @BeforeAll
    static void iniciarToolkitJavaFx() {
        // Task y Platform.runLater necesitan el toolkit de JavaFX iniciado.
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException yaIniciado) {
            // Otra clase de prueba ya lo inició: no hay nada que hacer.
        }
    }

    @BeforeEach
    void preparar() throws Exception {
        dao = mock(IConexionDAO.class);
        conexionJdbc = mock(Connection.class);
        statement = mock(Statement.class);
        resultSet = mock(ResultSet.class);
        metaData = mock(ResultSetMetaData.class);
        conexion = new Conexion("local", "localhost", 3306, "tienda", "usuario", "clave");
        ejecutor = new EjecutorQueryAsync();
        entro = new CountDownLatch(1);
        liberar = new CountDownLatch(1);

        doReturn(conexionJdbc).when(dao).abrir(any(Conexion.class));
        doReturn(statement).when(conexionJdbc).createStatement();
    }

    @AfterEach
    void liberarHilosPendientes() {
        // Si una prueba falló a medias, evita dejar hilos de fondo bloqueados.
        liberar.countDown();
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    /** Configura el JDBC simulado para devolver dos filas (id, nombre). */
    private void prepararSelect() throws SQLException {
        doReturn(resultSet).when(statement).executeQuery(anyString());
        doReturn(metaData).when(resultSet).getMetaData();
        doReturn(2).when(metaData).getColumnCount();
        doReturn("id").when(metaData).getColumnLabel(1);
        doReturn("nombre").when(metaData).getColumnLabel(2);
        when(resultSet.next()).thenReturn(true, true, false);
        when(resultSet.getObject(1)).thenReturn(1, 2);
        when(resultSet.getObject(2)).thenReturn("Ana", "Luis");
    }

    /** Respuesta que avisa que llegó al punto y espera hasta que se la libere. */
    private Answer<ResultSet> bloquearConsulta() {
        return invocacion -> {
            entro.countDown();
            liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
            return resultSet;
        };
    }

    /**
     * Respuesta que bloquea hasta que se cancele el statement y luego falla con
     * una SQLException, como haría un driver real al cancelar una consulta.
     */
    private Answer<ResultSet> bloquearYFallarAlCancelar() {
        return invocacion -> {
            entro.countDown();
            liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
            throw new SQLException("Consulta interrumpida por cancelación");
        };
    }

    private Capturador lanzar(String sql) {
        Capturador capturador = new Capturador();
        ejecutor.ejecutar(sql, conexion, dao, capturador.onSuccess, capturador.onError);
        return capturador;
    }

    private static <T> T esperar(CompletableFuture<T> futuro) throws Exception {
        return futuro.get(TIMEOUT_S, TimeUnit.SECONDS);
    }

    private static void esperarInicio(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(TIMEOUT_S, TimeUnit.SECONDS),
                "La consulta simulada no llegó al punto esperado a tiempo");
    }

    // ------------------------------------------------------------------
    // Validación de argumentos
    // ------------------------------------------------------------------

    @Nested
    class ValidacionDeArgumentos {

        @Test
        void sqlNuloLanzaNullPointerException() {
            assertThrows(NullPointerException.class,
                    () -> ejecutor.ejecutar(null, conexion, dao, null, null));
        }

        @Test
        void sqlVacioLanzaIllegalArgumentException() {
            assertThrows(IllegalArgumentException.class,
                    () -> ejecutor.ejecutar("", conexion, dao, null, null));
        }

        @Test
        void sqlSoloConEspaciosLanzaIllegalArgumentException() {
            assertThrows(IllegalArgumentException.class,
                    () -> ejecutor.ejecutar("   \t\n ", conexion, dao, null, null));
        }

        @Test
        void conexionNulaLanzaNullPointerException() {
            assertThrows(NullPointerException.class,
                    () -> ejecutor.ejecutar(SQL_SELECT, null, dao, null, null));
        }

        @Test
        void daoNuloLanzaNullPointerException() {
            assertThrows(NullPointerException.class,
                    () -> ejecutor.ejecutar(SQL_SELECT, conexion, null, null, null));
        }

        @Test
        void conArgumentosInvalidosNoSeAbreNingunaConexion() {
            assertThrows(IllegalArgumentException.class,
                    () -> ejecutor.ejecutar(" ", conexion, dao, null, null));
            assertThrows(NullPointerException.class,
                    () -> ejecutor.ejecutar(SQL_SELECT, null, dao, null, null));

            verifyNoInteractions(dao);
        }

        @Test
        void unArgumentoInvalidoNoDejaElEjecutorBloqueado() throws Exception {
            prepararSelect();
            assertThrows(NullPointerException.class,
                    () -> ejecutor.ejecutar(null, conexion, dao, null, null));

            ResultadoQuery resultado = esperar(lanzar(SQL_SELECT).exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
        }
    }

    // ------------------------------------------------------------------
    // Ejecución exitosa
    // ------------------------------------------------------------------

    @Nested
    class EjecucionExitosa {

        @Test
        void selectEntregaResultadoDeLecturaConColumnasYFilas() throws Exception {
            prepararSelect();

            Capturador capturador = lanzar(SQL_SELECT);
            ResultadoQuery resultado = esperar(capturador.exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
            assertEquals(List.of("id", "nombre"), resultado.getColumnas());
            assertEquals(2, resultado.getTotalFilas());
            assertEquals(List.<Object>of(1, "Ana"), resultado.getFilas().get(0));
            assertEquals(List.<Object>of(2, "Luis"), resultado.getFilas().get(1));
            assertFalse(capturador.error.isDone(), "No debe invocarse onError en un éxito");
        }

        @Test
        void sentenciaDeEscrituraEntregaFilasAfectadas() throws Exception {
            doReturn(3).when(statement).executeUpdate(anyString());

            ResultadoQuery resultado = esperar(lanzar("UPDATE clientes SET activo = 1").exito);

            assertEquals(ResultadoQuery.Tipo.ESCRITURA, resultado.getTipo());
            assertEquals(3, resultado.getFilasAfectadas());
        }

        @Test
        void selectSinFilasEntregaResultadoVacio() throws Exception {
            doReturn(resultSet).when(statement).executeQuery(anyString());
            doReturn(metaData).when(resultSet).getMetaData();
            doReturn(1).when(metaData).getColumnCount();
            doReturn("id").when(metaData).getColumnLabel(1);
            doReturn(false).when(resultSet).next();

            ResultadoQuery resultado = esperar(lanzar(SQL_SELECT).exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
            assertTrue(resultado.estaVacio());
            assertEquals(0, resultado.getTotalFilas());
        }

        @Test
        void onSuccessSeInvocaEnElHiloDeJavaFx() throws Exception {
            prepararSelect();

            Capturador capturador = lanzar(SQL_SELECT);
            esperar(capturador.exito);

            assertTrue(capturador.exitoEnHiloFx, "onSuccess debe ejecutarse en el hilo de JavaFX");
        }

        @Test
        void cierraLaConexionYElStatementAlTerminar() throws Exception {
            prepararSelect();

            esperar(lanzar(SQL_SELECT).exito);

            verify(conexionJdbc, timeout(2000)).close();
            verify(statement, atLeastOnce()).close();
            verify(dao, times(1)).abrir(any(Conexion.class));
        }

        @Test
        void funcionaSinCallbacks() throws Exception {
            prepararSelect();

            assertDoesNotThrow(() -> ejecutor.ejecutar(SQL_SELECT, conexion, dao, null, null));

            verify(conexionJdbc, timeout(2000)).close();
        }
    }

    // ------------------------------------------------------------------
    // Manejo de errores
    // ------------------------------------------------------------------

    @Nested
    class ManejoDeErrores {

        @Test
        void siElDaoFallaAlAbrirOnErrorRecibeLaMismaExcepcion() throws Exception {
            SQLException falla = new SQLException("host inaccesible");
            doThrow(falla).when(dao).abrir(any(Conexion.class));

            Capturador capturador = lanzar(SQL_SELECT);
            Throwable error = esperar(capturador.error);

            assertSame(falla, error);
            assertFalse(capturador.exito.isDone(), "No debe invocarse onSuccess ante un error");
            verifyNoInteractions(conexionJdbc);
        }

        @Test
        void siElDaoDevuelveConexionNulaOnErrorRecibeIllegalStateException() throws Exception {
            doReturn(null).when(dao).abrir(any(Conexion.class));

            Throwable error = esperar(lanzar(SQL_SELECT).error);

            assertInstanceOf(IllegalStateException.class, error);
            assertNotNull(error.getMessage());
            assertTrue(error.getMessage().contains("nula"));
        }

        @Test
        void siFallaLaSentenciaOnErrorRecibeErrorQueryConLaCausaOriginal() throws Exception {
            SQLException causa = new SQLException("error de sintaxis", "42000");
            doThrow(causa).when(statement).executeQuery(anyString());

            Throwable error = esperar(lanzar(SQL_SELECT).error);

            assertInstanceOf(ErrorQuery.class, error);
            assertSame(causa, error.getCause());
        }

        @Test
        void siLaConexionJdbcEstaCerradaOnErrorRecibeErrorQuery() throws Exception {
            doReturn(true).when(conexionJdbc).isClosed();

            Throwable error = esperar(lanzar(SQL_SELECT).error);

            assertInstanceOf(ErrorQuery.class, error);
            assertTrue(error.getMessage().contains("cerrada"));
        }

        @Test
        void cierraLaConexionYElStatementAunqueLaConsultaFalle() throws Exception {
            doThrow(new SQLException("falló")).when(statement).executeQuery(anyString());

            esperar(lanzar(SQL_SELECT).error);

            verify(conexionJdbc, timeout(2000)).close();
            verify(statement, atLeastOnce()).close();
        }

        @Test
        void onErrorSeInvocaEnElHiloDeJavaFx() throws Exception {
            doThrow(new SQLException("falló")).when(dao).abrir(any(Conexion.class));

            Capturador capturador = lanzar(SQL_SELECT);
            esperar(capturador.error);

            assertTrue(capturador.errorEnHiloFx, "onError debe ejecutarse en el hilo de JavaFX");
        }

        @Test
        void unErrorSinCallbackOnErrorNoLanzaExcepcionAlLlamador() throws Exception {
            doThrow(new SQLException("falló")).when(dao).abrir(any(Conexion.class));

            assertDoesNotThrow(() -> ejecutor.ejecutar(SQL_SELECT, conexion, dao, null, null));

            verify(dao, timeout(2000)).abrir(any(Conexion.class));
        }

        @Test
        void sinCallbackOnSuccessUnExitoNoGeneraErrores() throws Exception {
            prepararSelect();
            Capturador capturador = new Capturador();

            ejecutor.ejecutar(SQL_SELECT, conexion, dao, null, capturador.onError);

            verify(conexionJdbc, timeout(2000)).close();
            assertFalse(capturador.error.isDone());
        }
    }

    // ------------------------------------------------------------------
    // Asincronía y concurrencia
    // ------------------------------------------------------------------

    @Nested
    class AsincroniaYConcurrencia {

        @Test
        void ejecutarRetornaSinEsperarAQueTermineLaConsulta() throws Exception {
            prepararSelect();
            doAnswer(invocacion -> {
                entro.countDown();
                liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
                return conexionJdbc;
            }).when(dao).abrir(any(Conexion.class));
            Capturador capturador = new Capturador();

            assertTimeout(Duration.ofSeconds(2),
                    () -> ejecutor.ejecutar(SQL_SELECT, conexion, dao,
                            capturador.onSuccess, capturador.onError));

            esperarInicio(entro);
            assertFalse(capturador.exito.isDone(), "La consulta sigue bloqueada");
            liberar.countDown();
            assertEquals(ResultadoQuery.Tipo.LECTURA, esperar(capturador.exito).getTipo());
        }

        @Test
        void laConsultaCorreEnUnHiloDaemonDistintoAlLlamador() throws Exception {
            prepararSelect();
            AtomicReference<Thread> hiloDeConsulta = new AtomicReference<>();
            doAnswer(invocacion -> {
                hiloDeConsulta.set(Thread.currentThread());
                entro.countDown();
                liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
                return conexionJdbc;
            }).when(dao).abrir(any(Conexion.class));

            Capturador capturador = lanzar(SQL_SELECT);
            esperarInicio(entro);

            assertNotSame(Thread.currentThread(), hiloDeConsulta.get());
            assertTrue(hiloDeConsulta.get().isDaemon(),
                    "El hilo de fondo no debe impedir el cierre de la aplicación");
            liberar.countDown();
            esperar(capturador.exito);
        }

        @Test
        void unaSegundaEjecucionMientrasHayOtraEnCursoLanzaIllegalStateException() throws Exception {
            prepararSelect();
            doAnswer(invocacion -> {
                entro.countDown();
                liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
                return conexionJdbc;
            }).when(dao).abrir(any(Conexion.class));

            Capturador primera = lanzar(SQL_SELECT);
            esperarInicio(entro);

            assertThrows(IllegalStateException.class, () -> lanzar(SQL_SELECT));
            verify(dao, times(1)).abrir(any(Conexion.class));

            liberar.countDown();
            esperar(primera.exito);
        }

        @Test
        void elEjecutorSePuedeReutilizarTrasUnExito() throws Exception {
            prepararSelect();
            esperar(lanzar(SQL_SELECT).exito);

            ResultadoQuery segundo = esperar(lanzar(SQL_SELECT).exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, segundo.getTipo());
            verify(dao, times(2)).abrir(any(Conexion.class));
        }

        @Test
        void elEjecutorSePuedeReutilizarTrasUnFallo() throws Exception {
            SQLException falla = new SQLException("falló");
            doThrow(falla).doReturn(conexionJdbc).when(dao).abrir(any(Conexion.class));
            doReturn(3).when(statement).executeUpdate(anyString());

            assertSame(falla, esperar(lanzar(SQL_SELECT).error));
            ResultadoQuery segundo = esperar(lanzar("DELETE FROM clientes").exito);

            assertEquals(ResultadoQuery.Tipo.ESCRITURA, segundo.getTipo());
        }

        @Test
        void dosEjecutoresDistintosFuncionanEnParalelo() throws Exception {
            prepararSelect();
            doAnswer(invocacion -> {
                entro.countDown();
                liberar.await(TIMEOUT_S, TimeUnit.SECONDS);
                return conexionJdbc;
            }).when(dao).abrir(any(Conexion.class));
            Capturador lento = lanzar(SQL_SELECT);
            esperarInicio(entro);

            // El segundo ejecutor no se ve afectado por el primero, que sigue ocupado.
            EjecutorQueryAsync otro = new EjecutorQueryAsync();
            IConexionDAO otroDao = mock(IConexionDAO.class);
            SQLException falla = new SQLException("otro fallo");
            doThrow(falla).when(otroDao).abrir(any(Conexion.class));
            Capturador rapido = new Capturador();
            otro.ejecutar(SQL_SELECT, conexion, otroDao, rapido.onSuccess, rapido.onError);

            assertSame(falla, esperar(rapido.error));
            assertFalse(lento.exito.isDone(), "La primera consulta sigue en curso");

            liberar.countDown();
            esperar(lento.exito);
        }
    }

    // ------------------------------------------------------------------
    // Cancelación
    // ------------------------------------------------------------------

    @Nested
    class Cancelacion {

        @Test
        void sinConsultaActivaCancelarDevuelveFalse() {
            assertFalse(ejecutor.cancelarConsultaActiva());
        }

        @Test
        void despuesDeTerminarUnaConsultaCancelarDevuelveFalse() throws Exception {
            prepararSelect();
            esperar(lanzar(SQL_SELECT).exito);

            assertFalse(ejecutor.cancelarConsultaActiva());
            verify(statement, never()).cancel();
        }

        @Test
        void unaCancelacionPreviaNoAfectaALaSiguienteConsulta() throws Exception {
            prepararSelect();
            assertFalse(ejecutor.cancelarConsultaActiva());

            ResultadoQuery resultado = esperar(lanzar(SQL_SELECT).exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
        }

        @Test
        void conConsultaEnCursoCancelaElStatementYDevuelveTrue() throws Exception {
            doAnswer(bloquearYFallarAlCancelar()).when(statement).executeQuery(anyString());
            doAnswer(invocacion -> {
                liberar.countDown();
                return null;
            }).when(statement).cancel();

            lanzar(SQL_SELECT);
            esperarInicio(entro);

            assertTrue(ejecutor.cancelarConsultaActiva());
            verify(statement).cancel();
        }

        @Test
        void unaConsultaCanceladaEntregaConsultaCanceladaAOnError() throws Exception {
            doAnswer(bloquearYFallarAlCancelar()).when(statement).executeQuery(anyString());
            doAnswer(invocacion -> {
                liberar.countDown();
                return null;
            }).when(statement).cancel();

            Capturador capturador = lanzar(SQL_SELECT);
            esperarInicio(entro);
            ejecutor.cancelarConsultaActiva();

            Throwable error = esperar(capturador.error);

            assertInstanceOf(EjecutorQueryAsync.ConsultaCancelada.class, error);
            assertInstanceOf(ErrorQuery.class, error.getCause(),
                    "La causa debe ser el fallo que produjo el driver al cancelar");
            assertFalse(capturador.exito.isDone());
            verify(conexionJdbc, timeout(2000)).close();
        }

        @Test
        void siElDriverIgualDevuelveResultadoTrasCancelarSeDescarta() throws Exception {
            prepararSelect();
            doAnswer(bloquearConsulta()).when(statement).executeQuery(anyString());

            Capturador capturador = lanzar(SQL_SELECT);
            esperarInicio(entro);
            assertTrue(ejecutor.cancelarConsultaActiva());
            liberar.countDown();

            Throwable error = esperar(capturador.error);

            assertInstanceOf(EjecutorQueryAsync.ConsultaCancelada.class, error);
            assertNull(error.getCause());
            assertFalse(capturador.exito.isDone(), "El resultado de una consulta cancelada se descarta");
        }

        @Test
        void siCancelLanzaSQLExceptionCancelarDevuelveFalse() throws Exception {
            prepararSelect();
            doAnswer(bloquearConsulta()).when(statement).executeQuery(anyString());
            doThrow(new SQLException("el statement ya terminó")).when(statement).cancel();

            Capturador capturador = lanzar(SQL_SELECT);
            esperarInicio(entro);

            assertFalse(ejecutor.cancelarConsultaActiva());

            liberar.countDown();
            // La solicitud de cancelación queda registrada aunque el driver no la acepte.
            assertInstanceOf(EjecutorQueryAsync.ConsultaCancelada.class, esperar(capturador.error));
        }

        @Test
        void elEjecutorSePuedeReutilizarTrasUnaCancelacion() throws Exception {
            prepararSelect();
            doAnswer(bloquearYFallarAlCancelar()).doReturn(resultSet)
                    .when(statement).executeQuery(anyString());
            doAnswer(invocacion -> {
                liberar.countDown();
                return null;
            }).when(statement).cancel();

            Capturador cancelada = lanzar(SQL_SELECT);
            esperarInicio(entro);
            ejecutor.cancelarConsultaActiva();
            assertInstanceOf(EjecutorQueryAsync.ConsultaCancelada.class, esperar(cancelada.error));

            ResultadoQuery resultado = esperar(lanzar(SQL_SELECT).exito);

            assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
        }
    }

    // ------------------------------------------------------------------
    // ConsultaCancelada
    // ------------------------------------------------------------------

    @Nested
    class ConsultaCanceladaTest {

        @Test
        void elConstructorSinCausaDefineMensajeYNoTieneCausa() {
            EjecutorQueryAsync.ConsultaCancelada cancelada = new EjecutorQueryAsync.ConsultaCancelada();

            assertEquals("Consulta cancelada por el usuario", cancelada.getMessage());
            assertNull(cancelada.getCause());
        }

        @Test
        void elConstructorConCausaConservaLaCausaYElMensaje() {
            SQLException causa = new SQLException("interrumpida");

            EjecutorQueryAsync.ConsultaCancelada cancelada = new EjecutorQueryAsync.ConsultaCancelada(causa);

            assertEquals("Consulta cancelada por el usuario", cancelada.getMessage());
            assertSame(causa, cancelada.getCause());
        }

        @Test
        void esUnaRuntimeException() {
            assertInstanceOf(RuntimeException.class, new EjecutorQueryAsync.ConsultaCancelada());
        }
    }
}
