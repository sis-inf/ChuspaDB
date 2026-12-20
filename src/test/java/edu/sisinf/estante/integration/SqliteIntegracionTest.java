package edu.sisinf.chuspadb.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.dao.ConexionDAOSQLite;
import edu.sisinf.chuspadb.modelo.ColumnaInfo;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.Esquema;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import edu.sisinf.chuspadb.modelo.Tabla;
import edu.sisinf.chuspadb.modelo.TipoMotor;
import edu.sisinf.chuspadb.servicio.EjecutorQuery;
import edu.sisinf.chuspadb.servicio.ExploradorEsquemas;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración contra una base SQLite real en un archivo temporal ({@code @TempDir}), sin
 * mocks: conexión, creación de tablas con PK y FK, exploración de esquemas, DML y cierre de
 * recursos.
 */
class SqliteIntegracionTest {

  @TempDir Path directorio;

  private final ConexionDAOSQLite dao = new ConexionDAOSQLite();
  private final ExploradorEsquemas explorador = new ExploradorEsquemas();
  private final EjecutorQuery ejecutor = new EjecutorQuery();

  private Path archivoBd;
  private Conexion conexion;

  @BeforeEach
  void prepararConexion() {
    archivoBd = directorio.resolve("integracion.db");
    conexion = conexionSqlite(archivoBd.toString());
  }

  // ---------- Conexión ----------

  @Test
  void abreUnaConexionRealYLaProbeSoloParaConexionesValidas() throws Exception {
    try (Connection conn = dao.abrir(conexion)) {
      assertFalse(conn.isClosed());
      assertTrue(conn.isValid(2));
      assertTrue(conn.getMetaData().getURL().startsWith("jdbc:sqlite:"));
    }

    assertTrue(dao.probar(conexion));
    assertFalse(dao.probar(null));
    assertFalse(dao.probar(conexionSqlite(directorio.resolve("no-existe").resolve("x.db").toString())));
  }

  @Test
  void rechazaConexionesInvalidasConErrorConexion() {
    Conexion otroMotor = new Conexion("mysql", "localhost", 3306, "pruebas", "u", "p");
    otroMotor.setTipoMotor(TipoMotor.MYSQL);

    assertThrows(ErrorConexion.class, () -> dao.abrir(null));
    assertThrows(ErrorConexion.class, () -> dao.abrir(otroMotor));
    assertThrows(ErrorConexion.class, () -> dao.abrir(conexionSqlite("")));
    assertThrows(
        ErrorConexion.class,
        () -> dao.abrir(conexionSqlite(directorio.resolve("no-existe").resolve("x.db").toString())));
  }

  // ---------- Esquemas ----------

  @Test
  void exploraTablasColumnasClavesPrimariasYForaneas() throws Exception {
    crearEsquemaAcademico();

    try (Connection conn = dao.abrir(conexion)) {
      List<Esquema> esquemas = explorador.listarEsquemas(conn);
      assertEquals(1, esquemas.size());
      assertEquals("main", esquemas.get(0).getNombre());

      Set<String> tablas =
          explorador.listarTablas(conn, "main").stream()
              .map(Tabla::getNombre)
              .collect(Collectors.toSet());
      assertEquals(Set.of("departamento", "empleado"), tablas);

      List<ColumnaInfo> columnas = explorador.getColumnas(conn, "main", "empleado");
      assertEquals(
          List.of("id", "nombre", "salario", "departamento_id"),
          columnas.stream().map(ColumnaInfo::nombre).toList());
      ColumnaInfo id = columnas.get(0);
      ColumnaInfo nombre = columnas.get(1);
      ColumnaInfo salario = columnas.get(2);
      ColumnaInfo departamentoId = columnas.get(3);
      assertTrue(id.esPrimaryKey());
      assertFalse(nombre.esPrimaryKey());
      assertEquals("INTEGER", id.tipoSQL());
      assertEquals("TEXT", nombre.tipoSQL());
      assertFalse(nombre.nullable());
      assertEquals("0", salario.valorDefault());
      assertTrue(departamentoId.nullable());

      assertEquals(
          Map.of("departamento_id", "departamento"),
          explorador.getClavesForaneas(conn, "main", "empleado"));
      assertTrue(explorador.getClavesForaneas(conn, "main", "departamento").isEmpty());
    }

    assertTrue(dao.getTablas("main").containsAll(List.of("departamento", "empleado")));
  }

  // ---------- DML ----------

  @Test
  void ejecutaSelectInsertUpdateYDeleteConConteoRealDeFilas() throws Exception {
    crearEsquemaAcademico();

    try (Connection conn = dao.abrir(conexion)) {
      ResultadoQuery altaDepartamentos =
          ejecutor.ejecutar(
              conn,
              "INSERT INTO departamento (id, nombre) VALUES (1, 'Sistemas'), (2, 'Contabilidad')");
      assertEquals(ResultadoQuery.Tipo.ESCRITURA, altaDepartamentos.getTipo());
      assertEquals(2, altaDepartamentos.getFilasAfectadas());

      assertEquals(
          3,
          ejecutor
              .ejecutar(
                  conn,
                  "INSERT INTO empleado (id, nombre, salario, departamento_id) VALUES "
                      + "(1, 'Ana', 1000, 1), (2, 'Beto', 1200, 1), (3, 'Carla', 900, 2)")
              .getFilasAfectadas());

      ResultadoQuery seleccion =
          ejecutor.ejecutar(
              conn,
              "SELECT e.nombre AS empleado, d.nombre AS departamento "
                  + "FROM empleado e JOIN departamento d ON d.id = e.departamento_id "
                  + "ORDER BY e.id");
      assertEquals(ResultadoQuery.Tipo.LECTURA, seleccion.getTipo());
      assertEquals(List.of("empleado", "departamento"), seleccion.getColumnas());
      assertEquals(3, seleccion.getTotalFilas());
      assertEquals(List.of("Ana", "Sistemas"), seleccion.getFilas().get(0));
      assertEquals(List.of("Carla", "Contabilidad"), seleccion.getFilas().get(2));

      assertEquals(
          2,
          ejecutor
              .ejecutar(conn, "UPDATE empleado SET salario = salario + 100 WHERE departamento_id = 1")
              .getFilasAfectadas());
      assertEquals(1100.0, valorNumerico(conn, "SELECT salario FROM empleado WHERE id = 1"));

      assertEquals(1, ejecutor.ejecutar(conn, "DELETE FROM empleado WHERE id = 3").getFilasAfectadas());
      assertEquals(
          0, ejecutor.ejecutar(conn, "DELETE FROM empleado WHERE id = 999").getFilasAfectadas());
      assertEquals(2.0, valorNumerico(conn, "SELECT COUNT(*) FROM empleado"));
    }

    // Los datos están en disco: otra conexión nueva los ve.
    try (Connection otra = dao.abrir(conexion)) {
      assertEquals(2.0, valorNumerico(otra, "SELECT COUNT(*) FROM empleado"));
      assertEquals(2.0, valorNumerico(otra, "SELECT COUNT(*) FROM departamento"));
    }
  }

  @Test
  void rechazaSentenciasInvalidasYViolacionesDeClaveConErrorQuery() throws Exception {
    crearEsquemaAcademico();

    try (Connection conn = dao.abrir(conexion)) {
      try (Statement stmt = conn.createStatement()) {
        stmt.execute("PRAGMA foreign_keys = ON");
      }
      ejecutor.ejecutar(conn, "INSERT INTO departamento (id, nombre) VALUES (1, 'Sistemas')");

      assertThrows(ErrorQuery.class, () -> ejecutor.ejecutar(conn, "SELEC * FROM departamento"));
      assertThrows(ErrorQuery.class, () -> ejecutor.ejecutar(conn, "SELECT * FROM no_existe"));
      assertThrows(ErrorQuery.class, () -> ejecutor.ejecutar(conn, "   "));
      assertThrows(
          ErrorQuery.class,
          () -> ejecutor.ejecutar(conn, "INSERT INTO departamento (id, nombre) VALUES (1, 'Repetido')"));
      assertThrows(
          ErrorQuery.class,
          () ->
              ejecutor.ejecutar(
                  conn, "INSERT INTO empleado (id, nombre, departamento_id) VALUES (1, 'Ana', 99)"));
      assertEquals(1.0, valorNumerico(conn, "SELECT COUNT(*) FROM departamento"));
      assertEquals(0.0, valorNumerico(conn, "SELECT COUNT(*) FROM empleado"));
    }
  }

  // ---------- Cierre de recursos ----------

  @Test
  void cerrarLasConexionesLiberaElArchivoYLasOperacionesPosterioresFallan() throws Exception {
    crearEsquemaAcademico();
    Connection conn = dao.abrir(conexion);
    ejecutor.ejecutar(conn, "INSERT INTO departamento (id, nombre) VALUES (1, 'Sistemas')");

    conn.close();

    assertTrue(conn.isClosed());
    assertThrows(ErrorQuery.class, () -> ejecutor.ejecutar(conn, "SELECT * FROM departamento"));
    assertThrows(ErrorQuery.class, () -> explorador.listarTablas(conn, "main"));
    assertTrue(Files.exists(archivoBd));
    // Si quedara una conexión abierta, en Windows el archivo seguiría bloqueado.
    assertDoesNotThrow(() -> Files.delete(archivoBd));
    assertFalse(Files.exists(archivoBd));
  }

  // ---------- Utilidades ----------

  private static Conexion conexionSqlite(String ruta) {
    Conexion c = new Conexion("sqlite-test", "localhost", 0, ruta, "", "");
    c.setTipoMotor(TipoMotor.SQLITE);
    return c;
  }

  private void crearEsquemaAcademico() throws Exception {
    try (Connection conn = dao.abrir(conexion)) {
      ejecutor.ejecutar(
          conn, "CREATE TABLE departamento (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)");
      ejecutor.ejecutar(
          conn,
          "CREATE TABLE empleado ("
              + "id INTEGER PRIMARY KEY, "
              + "nombre TEXT NOT NULL, "
              + "salario REAL DEFAULT 0, "
              + "departamento_id INTEGER, "
              + "FOREIGN KEY (departamento_id) REFERENCES departamento(id))");
    }
  }

  private double valorNumerico(Connection conn, String sql) {
    ResultadoQuery resultado = ejecutor.ejecutar(conn, sql);
    return ((Number) resultado.getFilas().get(0).get(0)).doubleValue();
  }
}