package edu.sisinf.chuspadb.dao;

import java.sql.SQLException;
import edu.sisinf.chuspadb.core.ErrorQuery;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.TipoMotor;

class ConexionDAOPostgreSQLTest {

    private Conexion conexionValida() {
        Conexion conexion = new Conexion();
        conexion.setTipoMotor(TipoMotor.POSTGRESQL);
        conexion.setHost("localhost");
        conexion.setPuerto(5432);
        conexion.setBasedatos("inventario");
        conexion.setUsuario("postgres");
        conexion.setPassword("secreta");
        return conexion;
    }

    @Test
    void motorDevuelvePostgreSQL() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        assertEquals(TipoMotor.POSTGRESQL, dao.motor());
    }

    @Test
    void construirUrlUsaHostPuertoYBaseDeDatos() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setHost("192.168.1.20");
        conexion.setPuerto(5433);

        String url = dao.construirUrl(conexion);

        assertEquals("jdbc:postgresql://192.168.1.20:5433/inventario", url);
    }

    @Test
    void construirUrlUsaElPuertoPorDefectoSiNoSeIndica() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setPuerto(null);

        String url = dao.construirUrl(conexion);

        assertEquals("jdbc:postgresql://localhost:5432/inventario", url);
    }

    @Test
    void abrirFallaSiElMotorNoEsPostgreSQL() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setTipoMotor(TipoMotor.MYSQL);

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiElHostEstaVacio() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setHost("");

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiLaBaseDeDatosEstaVacia() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setBasedatos("   ");


        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirDevuelveLaConexionEntregadaPorElDriver() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Connection conexionSimulada = mock(Connection.class);

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                    .thenReturn(conexionSimulada);

            Connection resultado = dao.abrir(conexionValida());
            assertNotNull(resultado);

            assertSame(conexionSimulada, resultado);
        }
    }

    @Test
    void probarDevuelveFalseConCredencialesInvalidas() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setPuerto(65533);
        conexion.setBasedatos("base_inexistente");
        conexion.setUsuario("usuario_invalido");
        conexion.setPassword("password_invalido");

        assertFalse(dao.probar(conexion));
    }

    @Test
    void getTablasDevuelveLasTablasDeLaBaseDePrueba() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Connection conexionSimulada = mock(Connection.class);
        Statement sentencia = mock(Statement.class);
        ResultSet filas = mock(ResultSet.class);

        when(conexionSimulada.createStatement()).thenReturn(sentencia);
        when(sentencia.executeQuery(anyString())).thenReturn(filas);
        when(filas.next()).thenReturn(true, true, false);
        when(filas.getString("tablename")).thenReturn("estudiantes", "materias");

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString()))
                    .thenReturn(conexionSimulada);

            dao.abrir(conexionValida());
            List<String> tablas = dao.getTablas("prueba");

            assertEquals(List.of("estudiantes", "materias"), tablas);
        }
    }

    @Test
    void getTablasFallaSiNoSeAbrioUnaConexion() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        assertThrows(ErrorConexion.class, () -> dao.getTablas("base_inexistente"));
    }
    
    @Test
    void construirUrlRespetaLaSintaxisJdbcPostgresql() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setHost("db.interno.local");
        conexion.setPuerto(6543);
        conexion.setBasedatos("ventas");

        String url = dao.construirUrl(conexion);

        assertTrue(url.matches("jdbc:postgresql://[^:/]+:\\d+/[^/]+"),
                "La URL no respeta el formato jdbc:postgresql://host:puerto/base: " + url);
        assertEquals("jdbc:postgresql://db.interno.local:6543/ventas", url);
    }

    @Test
    void construirUrlUsaElPrefijoJdbcPostgresql() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        String url = dao.construirUrl(conexionValida());

        assertTrue(url.startsWith("jdbc:postgresql://"),
                "La URL no comienza con el prefijo jdbc:postgresql://: " + url);
    }

    @Test
    void construirUrlUsaElPuerto5432ConCualquierHostSiSeOmiteElPuerto() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setHost("10.0.0.5");
        conexion.setBasedatos("academico");
        conexion.setPuerto(null);

        String url = dao.construirUrl(conexion);

        assertEquals("jdbc:postgresql://10.0.0.5:5432/academico", url);
    }

    @Test
    void construirUrlConPuertoOmitidoRespetaLaSintaxis() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Conexion conexion = conexionValida();
        conexion.setPuerto(null);

        String url = dao.construirUrl(conexion);

        assertTrue(url.matches("jdbc:postgresql://[^:/]+:5432/[^/]+"),
                "La URL con puerto omitido no respeta el formato esperado: " + url);
    }

    @Test
    void abrirFallaSiLaConexionEsNula() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        assertThrows(ErrorConexion.class, () -> dao.abrir(null));
    }

    @Test
    void abrirFallaSiElHostEsNulo() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Conexion conexion = conexionValida();
        conexion.setHost(null);

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiLaBaseDeDatosEsNula() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Conexion conexion = conexionValida();
        conexion.setBasedatos(null);

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiElUsuarioEsNulo() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Conexion conexion = conexionValida();
        conexion.setUsuario(null);

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirFallaSiLaPasswordEsNula() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Conexion conexion = conexionValida();
        conexion.setPassword(null);

        assertThrows(ErrorConexion.class, () -> dao.abrir(conexion));
    }

    @Test
    void abrirLanzaErrorConexionSiFallaElDriver() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        SQLException excepcion = new SQLException("Error de conexión");

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(
                anyString(), anyString(), anyString()))
                .thenThrow(excepcion);

            ErrorConexion error = assertThrows(
                    ErrorConexion.class,
                    () -> dao.abrir(conexionValida()));

            assertNotNull(error.getCause());
            assertEquals("Error de conexión", error.getCause().getMessage());
        }
    }

    @Test
    void getTablasFallaSiElNombreDeBaseDeDatosEsNulo() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Connection conexionSimulada = mock(Connection.class);

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(
                    anyString(), anyString(), anyString()))
                    .thenReturn(conexionSimulada);

            dao.abrir(conexionValida());

            assertThrows(ErrorConexion.class, () -> dao.getTablas(null));
        }
    }

    @Test
    void getTablasFallaSiElNombreDeBaseDeDatosEstaVacio() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();
        Connection conexionSimulada = mock(Connection.class);

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(
                    anyString(), anyString(), anyString()))
                    .thenReturn(conexionSimulada);

            dao.abrir(conexionValida());

            assertThrows(ErrorConexion.class, () -> dao.getTablas("   "));
        }
    }

    @Test
    void getTablasLanzaErrorQuerySiFallaLaConsulta() throws Exception {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        Connection conexionInicial = mock(Connection.class);
        Connection conexionConsulta = mock(Connection.class);
        Statement sentencia = mock(Statement.class);

        when(conexionConsulta.createStatement()).thenReturn(sentencia);
        when(sentencia.executeQuery(anyString()))
                .thenThrow(new SQLException("Error al consultar tablas"));

        try (MockedStatic<DriverManager> driver = mockStatic(DriverManager.class)) {
            driver.when(() -> DriverManager.getConnection(
                    anyString(), anyString(), anyString()))
                    .thenReturn(conexionInicial, conexionConsulta);

            dao.abrir(conexionValida());

            ErrorQuery error = assertThrows(
                    ErrorQuery.class,
                    () -> dao.getTablas("inventario"));

            assertNotNull(error.getCause());
            assertEquals(
                    "Error al consultar tablas",
                    error.getCause().getMessage());
        }
    }

    @Test
    void probarDevuelveFalseSiLaConexionEsNula() {
        ConexionDAOPostgreSQL dao = new ConexionDAOPostgreSQL();

        assertEquals(false, dao.probar(null));
    }

}
