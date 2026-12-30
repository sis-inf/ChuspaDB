package edu.sisinf.chuspadb.dao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.TipoMotor;

class ConexionDAOSQLiteTest {

    @TempDir
    Path carpetaTemporal;

    private Conexion conexionHacia(Path archivo) {
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);
        conexion.setBasedatos(archivo.toString());
        return conexion;
    }

    @Test
    void motorDevuelveSQLite() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertEquals(TipoMotor.SQLITE, dao.motor());
    }

    @Test
    void construirUrlUsaLaRutaDeLaBaseDeDatos() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);
        conexion.setBasedatos("prueba.db");

        String url = dao.construirUrl(conexion);

        assertEquals("jdbc:sqlite:prueba.db", url);
    }

    @Test
    void abrirFallaSiElMotorNoEsSQLite() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.MYSQL);
        conexion.setBasedatos("prueba.db");

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiLaBaseDeDatosEstaVacia() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);
        conexion.setBasedatos("   ");

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirDevuelveUnaConexionValidaSobreUnaBaseDeDatosReal() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(archivo))) {
            assertNotNull(conn);
            assertTrue(conn.isValid(3));
        }
    }

    @Test
    void probarDevuelveTrueSobreUnaBaseDeDatosReal() {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertTrue(dao.probar(conexionHacia(archivo)));
    }

    @Test
    void getTablasDevuelveLasTablasDeLaBaseDePrueba() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + archivo);
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE estudiantes (id INTEGER PRIMARY KEY, nombre TEXT)");
            sentencia.execute("CREATE TABLE materias (id INTEGER PRIMARY KEY, nombre TEXT)");
        }

        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        dao.abrir(conexionHacia(archivo)).close();

        List<String> tablas = dao.getTablas(archivo.toString());

        assertTrue(tablas.contains("estudiantes"));
        assertTrue(tablas.contains("materias"));
    }

    @Test
    void getTablasFallaSiNoSeAbrioUnaConexion() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertThrows(ErrorConexion.class, () -> dao.getTablas("cualquiera.db"));
    }

    @Test
    void probarDevuelveFalseSiLaRutaNoExiste() {
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);
        conexion.setBasedatos(
                carpetaTemporal.resolve("carpeta-inexistente").resolve("x.db").toString());

        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertFalse(dao.probar(conexion));
    }

    // -------------------------------------------------------------------------
    // Ciclo de vida de la conexión: apertura y cierre
    // -------------------------------------------------------------------------

    @Test
    void conexionAbiertaPorElDaoSeCierraCorrectamente() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        Connection conn = dao.abrir(conexionHacia(archivo));
        assertFalse(conn.isClosed());

        conn.close();

        assertTrue(conn.isClosed());
        // Una conexión cerrada ya no puede usarse
        assertThrows(SQLException.class, conn::createStatement);
    }

    // -------------------------------------------------------------------------
    // DDL, inserción y lectura a través de la conexión del DAO
    // -------------------------------------------------------------------------

    @Test
    void ddlCreaUnaTablaYLosRegistrosInsertadosSeRecuperan() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(archivo));
             Statement sentencia = conn.createStatement()) {

            sentencia.execute("CREATE TABLE estudiantes (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)");
            sentencia.executeUpdate("INSERT INTO estudiantes VALUES (1, 'Ana')");
            sentencia.executeUpdate("INSERT INTO estudiantes VALUES (2, 'Luis')");

            try (ResultSet rs = sentencia.executeQuery(
                    "SELECT id, nombre FROM estudiantes ORDER BY id")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt("id"));
                assertEquals("Ana", rs.getString("nombre"));

                assertTrue(rs.next());
                assertEquals(2, rs.getInt("id"));
                assertEquals("Luis", rs.getString("nombre"));

                assertFalse(rs.next());
            }
        }
    }

    @Test
    void getTablasListaLasTablasCreadasConLaConexionDelDao() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(archivo));
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE cursos (id INTEGER PRIMARY KEY)");
        }

        List<String> tablas = dao.getTablas(archivo.toString());

        assertTrue(tablas.contains("cursos"));
    }

    @Test
    void tablaEliminadaConDropYaNoApareceEnLaBase() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(archivo));
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE temporal (id INTEGER)");
            sentencia.execute("DROP TABLE temporal");
        }

        assertFalse(dao.getTablas(archivo.toString()).contains("temporal"));
    }

    // -------------------------------------------------------------------------
    // Desconexión limpia: los datos persisten al cerrar y reabrir
    // -------------------------------------------------------------------------

    @Test
    void losDatosPersistenAlCerrarYReabrirLaConexion() throws Exception {
        Path archivo = carpetaTemporal.resolve("prueba.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(archivo));
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE estudiantes (id INTEGER PRIMARY KEY, nombre TEXT)");
            sentencia.executeUpdate("INSERT INTO estudiantes VALUES (1, 'Marta')");
        }

        assertTrue(Files.exists(archivo));

        // Se abre una conexión nueva sobre el mismo archivo
        try (Connection conn = dao.abrir(conexionHacia(archivo));
             Statement sentencia = conn.createStatement();
             ResultSet rs = sentencia.executeQuery("SELECT nombre FROM estudiantes")) {
            assertTrue(rs.next());
            assertEquals("Marta", rs.getString("nombre"));
            assertFalse(rs.next());
        }
    }

    // -------------------------------------------------------------------------
    // SQLite en memoria (":memory:")
    // -------------------------------------------------------------------------

    private Conexion conexionEnMemoria() {
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);
        conexion.setBasedatos(":memory:");
        return conexion;
    }

    @Test
    void construirUrlEnMemoriaGeneraLaUrlJdbcCorrecta() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertEquals("jdbc:sqlite::memory:", dao.construirUrl(conexionEnMemoria()));
    }

    @Test
    void abrirEnMemoriaDevuelveUnaConexionValidaYAbierta() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria())) {
            assertNotNull(conn);
            assertFalse(conn.isClosed());
            assertTrue(conn.isValid(1));
        }
    }

    @Test
    void abrirEnMemoriaNoCreaNingunArchivoEnDisco() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria())) {
            assertTrue(conn.isValid(1));
        }

        assertFalse(Files.exists(Path.of(":memory:")));
    }

    @Test
    void probarEnMemoriaDevuelveTrue() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertTrue(dao.probar(conexionEnMemoria()));
    }

    @Test
    void baseEnMemoriaPermiteCrearInsertarYLeerDatos() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE notas (id INTEGER PRIMARY KEY, valor INTEGER)");
            assertEquals(1, sentencia.executeUpdate("INSERT INTO notas VALUES (1, 95)"));

            try (ResultSet rs = sentencia.executeQuery("SELECT valor FROM notas WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals(95, rs.getInt("valor"));
                assertFalse(rs.next());
            }
        }
    }

    @Test
    void cadaConexionEnMemoriaEsUnaBaseIndependiente() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection primera = dao.abrir(conexionEnMemoria());
             Connection segunda = dao.abrir(conexionEnMemoria());
             Statement s1 = primera.createStatement();
             Statement s2 = segunda.createStatement()) {
            s1.execute("CREATE TABLE solo_en_la_primera (id INTEGER)");

            assertThrows(SQLException.class,
                    () -> s2.executeQuery("SELECT * FROM solo_en_la_primera"));
        }
    }

    @Test
    void getTablasEnMemoriaDevuelveListaVaciaPorqueAbreUnaBaseNueva() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE invisible (id INTEGER)");

            List<String> tablas = dao.getTablas(":memory:");

            assertNotNull(tablas);
            assertTrue(tablas.isEmpty());
        }
    }

    @Test
    void losDatosEnMemoriaSePierdenAlCerrarLaConexion() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("CREATE TABLE efimera (id INTEGER)");
        }

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            assertThrows(SQLException.class,
                    () -> sentencia.executeQuery("SELECT * FROM efimera"));
        }
    }

    // -------------------------------------------------------------------------
    // Timeout: validación de conexión, consultas y bloqueos
    // -------------------------------------------------------------------------

    @Test
    void isValidConTimeoutCeroIndicaSinLimiteYDevuelveTrue() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria())) {
            assertTrue(conn.isValid(0));
        }
    }

    @Test
    void isValidDevuelveFalseEnUnaConexionCerrada() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        Connection conn = dao.abrir(conexionEnMemoria());
        conn.close();

        assertFalse(conn.isValid(1));
    }

    @Test
    void setQueryTimeoutGuardaElValorConfigurado() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            assertEquals(0, sentencia.getQueryTimeout());

            sentencia.setQueryTimeout(2);

            assertEquals(2, sentencia.getQueryTimeout());
        }
    }

    @Test
    void setQueryTimeoutNegativoLanzaSQLException() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            assertThrows(SQLException.class, () -> sentencia.setQueryTimeout(-1));
        }
    }

    @Test
    void pragmaBusyTimeoutSeAplicaSobreLaConexionDelDao() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionEnMemoria());
             Statement sentencia = conn.createStatement()) {
            sentencia.execute("PRAGMA busy_timeout = 1500");

            try (ResultSet rs = sentencia.executeQuery("PRAGMA busy_timeout")) {
                assertTrue(rs.next());
                assertEquals(1500, rs.getInt(1));
            }
        }
    }

    @Test
    void escrituraBloqueadaFallaPorTimeoutSinQuedarseColgada() throws Exception {
        Path archivo = carpetaTemporal.resolve("bloqueo.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection bloqueadora = dao.abrir(conexionHacia(archivo));
             Statement s1 = bloqueadora.createStatement()) {
            s1.execute("CREATE TABLE datos (id INTEGER)");
            s1.execute("BEGIN EXCLUSIVE");

            try (Connection bloqueada = dao.abrir(conexionHacia(archivo));
                 Statement s2 = bloqueada.createStatement()) {
                s2.execute("PRAGMA busy_timeout = 200");

                long inicio = System.nanoTime();
                assertTimeout(Duration.ofSeconds(5), () -> {
                    assertThrows(SQLException.class,
                            () -> s2.executeUpdate("INSERT INTO datos VALUES (1)"));
                });
                long transcurridoMs = (System.nanoTime() - inicio) / 1_000_000;

                assertTrue(transcurridoMs >= 100,
                        "Debió esperar el busy_timeout antes de fallar, esperó " + transcurridoMs + " ms");
            }

            s1.execute("ROLLBACK");
        }
    }

    @Test
    void probarRespondeDentroDeUnTiempoRazonable() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        boolean resultado = assertTimeout(Duration.ofSeconds(5),
                () -> dao.probar(conexionEnMemoria()));

        assertTrue(resultado);
    }

    @Test
    void probarFallaRapidoCuandoLaRutaNoExiste() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Conexion conexion = conexionHacia(
                carpetaTemporal.resolve("no-existe").resolve("x.db"));

        boolean resultado = assertTimeout(Duration.ofSeconds(5), () -> dao.probar(conexion));

        assertFalse(resultado);
    }

    // -------------------------------------------------------------------------
    // Manejo asíncrono: varias conexiones en paralelo
    // -------------------------------------------------------------------------

    @Test
    void probarEnParaleloDevuelveTrueEnTodasLasTareas() throws Exception {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<CompletableFuture<Boolean>> tareas = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tareas.add(CompletableFuture.supplyAsync(
                        () -> dao.probar(conexionEnMemoria()), pool));
            }

            CompletableFuture.allOf(tareas.toArray(new CompletableFuture[0]))
                    .get(10, TimeUnit.SECONDS);

            for (CompletableFuture<Boolean> tarea : tareas) {
                assertTrue(tarea.get());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    // -------------------------------------------------------------------------
    // Validaciones de entrada y manejo de excepciones
    // -------------------------------------------------------------------------

    @Test
    void construirUrlConConexionNulaLanzaIllegalArgumentException() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> dao.construirUrl(null));
        assertEquals("El objeto de conexión no puede ser nulo.", ex.getMessage());
    }

    @Test
    void abrirConConexionNulaLanzaErrorConexion() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        ErrorConexion ex = assertThrows(ErrorConexion.class, () -> dao.abrir(null));
        assertEquals("Los datos de conexión a SQLite no pueden ser nulos.", ex.getMessage());
    }

    @Test
    void abrirConRutaNulaLanzaErrorConexion() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.SQLITE);

        ErrorConexion ex = assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
        assertEquals("La ruta de la base de datos no puede estar vacía.", ex.getMessage());
    }

    @Test
    void abrirSinMotorLanzaErrorConexion() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Conexion conexion = new Conexion();
        conexion.setBasedatos(":memory:");

        ErrorConexion ex = assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
        assertEquals("El motor de la conexión no es SQLite.", ex.getMessage());
    }

    @Test
    void abrirEnRutaInexistenteEnvuelveLaSQLExceptionEnErrorConexion() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Path ruta = carpetaTemporal.resolve("no-existe").resolve("x.db");

        ErrorConexion ex = assertThrows(ErrorConexion.class,
                () -> dao.abrir(conexionHacia(ruta)));

        assertTrue(ex.getMessage().startsWith("No se pudo establecer la conexión con SQLite"));
        assertTrue(ex.getMessage().contains(ruta.toString()));
        assertInstanceOf(SQLException.class, ex.getCause());
    }

    @Test
    void abrirFallidoNoDejaUnaConexionActivaParaGetTablas() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Path ruta = carpetaTemporal.resolve("no-existe").resolve("x.db");

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexionHacia(ruta)));

        ErrorConexion ex = assertThrows(ErrorConexion.class, () -> dao.getTablas("x.db"));
        assertTrue(ex.getMessage().startsWith("No hay una conexión activa"));
    }

    @Test
    void getTablasUsaLaUltimaConexionAbierta() throws Exception {
        Path primera = carpetaTemporal.resolve("primera.db");
        Path segunda = carpetaTemporal.resolve("segunda.db");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(conexionHacia(primera));
             Statement s = conn.createStatement()) {
            s.execute("CREATE TABLE de_la_primera (id INTEGER)");
        }
        try (Connection conn = dao.abrir(conexionHacia(segunda));
             Statement s = conn.createStatement()) {
            s.execute("CREATE TABLE de_la_segunda (id INTEGER)");
        }

        List<String> tablas = dao.getTablas("ignorado");

        assertTrue(tablas.contains("de_la_segunda"));
        assertFalse(tablas.contains("de_la_primera"));
    }

    @Test
    void probarConConexionNulaDevuelveFalse() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertFalse(dao.probar(null));
    }

    @Test
    void probarConMotorDistintoDevuelveFalse() {
        ConexionDAOSQLite dao = new ConexionDAOSQLite();
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.POSTGRESQL);
        conexion.setBasedatos(":memory:");

        assertFalse(dao.probar(conexion));
    }

    // -------------------------------------------------------------------------
    // Pruebas con Mockito sobre el objeto Conexion
    // -------------------------------------------------------------------------

    @Test
    void abrirConConexionSimuladaLeeMotorYRuta() throws Exception {
        Conexion simulada = mock(Conexion.class);
        when(simulada.getTipoMotor()).thenReturn(TipoMotor.SQLITE);
        when(simulada.getBasedatos()).thenReturn(":memory:");
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        try (Connection conn = dao.abrir(simulada)) {
            assertTrue(conn.isValid(1));
        }

        verify(simulada).getTipoMotor();
        verify(simulada, atLeastOnce()).getBasedatos();
    }

    @Test
    void abrirConMotorSimuladoIncorrectoNoConsultaLaRuta() {
        Conexion simulada = mock(Conexion.class);
        when(simulada.getTipoMotor()).thenReturn(TipoMotor.MYSQL);
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertThrows(ErrorConexion.class, () -> dao.abrir(simulada));

        verify(simulada).getTipoMotor();
        verify(simulada, never()).getBasedatos();
    }

    @Test
    void probarDevuelveFalseSiLaConexionLanzaUnaExcepcionInesperada() {
        Conexion simulada = mock(Conexion.class);
        when(simulada.getTipoMotor()).thenThrow(new IllegalStateException("falla simulada"));
        ConexionDAOSQLite dao = new ConexionDAOSQLite();

        assertFalse(dao.probar(simulada));

        verify(simulada).getTipoMotor();
    }
}