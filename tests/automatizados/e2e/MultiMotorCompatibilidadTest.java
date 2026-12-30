package edu.sisinf.chuspadb.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.sisinf.chuspadb.dao.ConexionDAOMySQL;
import edu.sisinf.chuspadb.dao.ConexionDAOPostgreSQL;
import edu.sisinf.chuspadb.dao.IConexionDAO;
import edu.sisinf.chuspadb.modelo.ColumnaInfo;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.Esquema;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import edu.sisinf.chuspadb.modelo.Tabla;
import edu.sisinf.chuspadb.modelo.TipoMotor;
import edu.sisinf.chuspadb.servicio.EjecutorQuery;
import edu.sisinf.chuspadb.servicio.ExploradorEsquemas;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Compatibilidad multi-motor (E2E) contra MySQL 8 y PostgreSQL 16.
 *
 * <p>Solo se ejecuta si {@code CHUSPADB_E2E=true}; en otro caso se omite.
 *
 * <p>Variables de entorno (entre paréntesis, el valor por defecto de docker-compose.yml):
 * <ul>
 *   <li>CHUSPADB_E2E (obligatoria: true)</li>
 *   <li>MYSQL_HOST (localhost), MYSQL_PORT (3307), MYSQL_DATABASE (chuspadb_test),
 *       MYSQL_USER (chuspa), MYSQL_PASSWORD (chuspa_lab)</li>
 *   <li>POSTGRES_HOST (localhost), POSTGRES_PORT (5433), POSTGRES_DB (chuspadb_test),
 *       POSTGRES_USER (chuspa), POSTGRES_PASSWORD (chuspa_lab)</li>
 * </ul>
 *
 * <p>Maven no compila la carpeta tests/automatizados, por eso se copia temporalmente:
 * <pre>
 * docker compose up -d
 * mkdir -p src/test/java/edu/sisinf/chuspadb/e2e
 * cp tests/automatizados/e2e/MultiMotorCompatibilidadTest.java src/test/java/edu/sisinf/chuspadb/e2e/
 * CHUSPADB_E2E=true mvn test -Dtest=MultiMotorCompatibilidadTest
 * rm -r src/test/java/edu/sisinf/chuspadb/e2e
 * </pre>
 */
@EnabledIfEnvironmentVariable(named = "CHUSPADB_E2E", matches = "true")
class MultiMotorCompatibilidadTest {

  private final EjecutorQuery ejecutor = new EjecutorQuery();
  private final ExploradorEsquemas explorador = new ExploradorEsquemas();

  @ParameterizedTest
  @EnumSource(names = {"MYSQL", "POSTGRESQL"})
  void mismaSecuenciaFuncionaEnCadaMotor(TipoMotor motor) throws Exception {
    Conexion datos = datosDe(motor);
    IConexionDAO dao = motor == TipoMotor.MYSQL
        ? new ConexionDAOMySQL()
        : new ConexionDAOPostgreSQL();
    String tabla = "e2e_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

    try (Connection conexion = dao.abrir(datos)) {
      assertTrue(conexion.isValid(3), "La conexión debe ser válida");
      ejecutor.ejecutar(conexion, "CREATE TABLE " + tabla + " ("
          + "id INTEGER PRIMARY KEY, "
          + "nombre VARCHAR(100) NOT NULL, "
          + "precio DECIMAL(10,2))");
      try {
        verificarEsquema(conexion, datos.getBasedatos(), tabla);
        verificarConsultasParametrizadas(conexion, tabla);
      } finally {
        ejecutor.ejecutar(conexion, "DROP TABLE " + tabla);
      }
    }
  }

  private void verificarEsquema(Connection conexion, String baseDatos, String tabla) {
    assertTrue(explorador.listarEsquemas(conexion).stream()
        .map(Esquema::getNombre)
        .anyMatch(baseDatos::equals), "Falta la base de datos " + baseDatos);

    assertTrue(explorador.listarTablas(conexion, baseDatos).stream()
        .map(Tabla::getNombre)
        .anyMatch(tabla::equals), "Falta la tabla " + tabla);

    List<ColumnaInfo> columnas = explorador.getColumnas(conexion, baseDatos, tabla);
    assertEquals(List.of("id", "nombre", "precio"),
        columnas.stream().map(ColumnaInfo::nombre).toList());
    assertTrue(columnas.get(0).esPrimaryKey());
    assertFalse(columnas.get(1).esPrimaryKey());
    assertFalse(columnas.get(1).nullable());
    assertEquals(100, columnas.get(1).tamano());
    assertTrue(columnas.get(2).nullable());
  }

  private void verificarConsultasParametrizadas(Connection conexion, String tabla)
      throws SQLException {
    String insertar = "INSERT INTO " + tabla + " (id, nombre, precio) VALUES (?, ?, ?)";
    try (PreparedStatement sentencia = conexion.prepareStatement(insertar)) {
      insertarFila(sentencia, 1, "Chuspa ñandú", new BigDecimal("10.50"));
      insertarFila(sentencia, 2, "O'Brien", null);
    }

    String actualizar = "UPDATE " + tabla + " SET precio = ? WHERE id = ?";
    try (PreparedStatement sentencia = conexion.prepareStatement(actualizar)) {
      sentencia.setBigDecimal(1, new BigDecimal("20.00"));
      sentencia.setInt(2, 2);
      assertEquals(1, sentencia.executeUpdate());
    }

    String consultar = "SELECT nombre, precio FROM " + tabla + " WHERE id = ?";
    try (PreparedStatement sentencia = conexion.prepareStatement(consultar)) {
      sentencia.setInt(1, 2);
      try (ResultSet resultado = sentencia.executeQuery()) {
        assertTrue(resultado.next());
        assertEquals("O'Brien", resultado.getString("nombre"));
        assertEquals(new BigDecimal("20.00"), resultado.getBigDecimal("precio"));
        assertFalse(resultado.next());
      }
    }

    assertEquals(1, ejecutor.ejecutar(conexion, "DELETE FROM " + tabla + " WHERE id = 2")
        .getFilasAfectadas());

    ResultadoQuery lectura = ejecutor.ejecutar(conexion, "SELECT id, nombre FROM " + tabla);
    assertEquals(List.of("id", "nombre"), lectura.getColumnas());
    assertEquals(1, lectura.getTotalFilas());
    assertNotNull(lectura.getFilas().get(0).get(1));
    assertEquals("Chuspa ñandú", lectura.getFilas().get(0).get(1));
  }

  private static void insertarFila(PreparedStatement sentencia, int id, String nombre,
      BigDecimal precio) throws SQLException {
    sentencia.setInt(1, id);
    sentencia.setString(2, nombre);
    sentencia.setBigDecimal(3, precio);
    assertEquals(1, sentencia.executeUpdate());
  }

  private static Conexion datosDe(TipoMotor motor) {
    boolean mysql = motor == TipoMotor.MYSQL;
    String prefijo = mysql ? "MYSQL_" : "POSTGRES_";
    Conexion datos = new Conexion();
    // setTipoMotor reinicia el puerto: debe llamarse antes de setPuerto.
    datos.setTipoMotor(motor);
    datos.setHost(env(prefijo + "HOST", "localhost"));
    datos.setPuerto(Integer.valueOf(env(prefijo + "PORT", mysql ? "3307" : "5433")));
    datos.setBasedatos(env(mysql ? "MYSQL_DATABASE" : "POSTGRES_DB", "chuspadb_test"));
    datos.setUsuario(env(prefijo + "USER", "chuspa"));
    datos.setPassword(env(prefijo + "PASSWORD", "chuspa_lab"));
    return datos;
  }

  private static String env(String nombre, String porDefecto) {
    String valor = System.getenv(nombre);
    return valor == null || valor.isBlank() ? porDefecto : valor;
  }
}
