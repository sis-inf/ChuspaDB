package edu.sisinf.chuspadb.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.core.ErrorConexion;
import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.dao.ConexionDAOSQLite;
import edu.sisinf.chuspadb.dao.IConexionDAO;
import edu.sisinf.chuspadb.dao.RepositorioConexionesJSON;
import edu.sisinf.chuspadb.modelo.ColumnaInfo;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.EntradaHistorial;
import edu.sisinf.chuspadb.modelo.Esquema;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import edu.sisinf.chuspadb.modelo.Tabla;
import edu.sisinf.chuspadb.modelo.TipoMotor;
import edu.sisinf.chuspadb.servicio.EjecutorQueryAsync;
import edu.sisinf.chuspadb.servicio.ExploradorEsquemas;
import edu.sisinf.chuspadb.servicio.ExportadorCSV;
import edu.sisinf.chuspadb.servicio.ExportadorJSON;
import edu.sisinf.chuspadb.servicio.HistorialQuerys;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

/**
 * Flujo extremo a extremo sobre una base SQLite real (sin Docker ni variables de entorno).
 *
 * <p>Encadena: persistencia de la conexión en {@link RepositorioConexionesJSON}, apertura,
 * exploración del esquema, {@code INSERT} y {@code SELECT} con {@link EjecutorQueryAsync},
 * registro en {@link HistorialQuerys} y exportación a CSV y JSON. Al final verifica el
 * resultado en disco y que no queden hilos ni conexiones abiertas.
 *
 * <p>Todo se crea en un {@code @TempDir}; {@code user.home} se redirige ahí para que el
 * historial no toque el home real del usuario.
 *
 * <p>Maven no compila la carpeta tests/automatizados, por eso se copia temporalmente:
 * <pre>
 * mkdir -p src/test/java/edu/sisinf/chuspadb/e2e
 * cp tests/automatizados/e2e/FlujoConexionConsultaE2ETest.java src/test/java/edu/sisinf/chuspadb/e2e/
 * mvn test -Dtest=FlujoConexionConsultaE2ETest
 * rm -r src/test/java/edu/sisinf/chuspadb/e2e
 * </pre>
 */
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class FlujoConexionConsultaE2ETest {

  private static final String SELECT_TODO =
      "SELECT id, nombre, precio FROM productos ORDER BY id";
  private static final String INSERT =
      "INSERT INTO productos (id, nombre, precio) VALUES (4, 'Taladro', 120.0)";
  private static final String ESQUEMA_SQLITE = "main";
  private static final String PREFIJO_EJECUTOR =
      "edu.sisinf.chuspadb.servicio.EjecutorQueryAsync";

  @TempDir
  Path temporal;

  private String homeOriginal;
  private Path home;
  private Path archivoBd;
  private DaoRastreado dao;
  private EjecutorQueryAsync ejecutorAsync;

  @BeforeAll
  static void iniciarToolkitJavaFX() throws InterruptedException {
    CountDownLatch listo = new CountDownLatch(1);
    try {
      Platform.startup(listo::countDown);
    } catch (IllegalStateException yaIniciado) {
      listo.countDown();
    }
    assertTrue(listo.await(15, TimeUnit.SECONDS), "El toolkit de JavaFX no arrancó");
    Platform.setImplicitExit(false);
  }

  @BeforeEach
  void preparar() throws Exception {
    homeOriginal = System.getProperty("user.home");
    home = temporal.resolve("home");
    Files.createDirectories(home);
    System.setProperty("user.home", home.toString());

    // Protección: el historial nunca debe escribir fuera del directorio temporal.
    Path historial = ConfiguracionApp.resolverArchivoEnHome("historial.json");
    assertTrue(historial.startsWith(home),
        "El historial apunta fuera del TempDir: " + historial);

    archivoBd = temporal.resolve("e2e.db");
    sembrarBaseDeDatos();
    dao = new DaoRastreado();
    ejecutorAsync = new EjecutorQueryAsync();
  }

  @AfterEach
  void restaurarHome() {
    System.setProperty("user.home", homeOriginal);
  }

  @Test
  void flujoCompletoConexionConsultaHistorialYExportacion() throws Exception {
    // 1. Persistencia de la conexión en JSON y recarga con otra instancia.
    File archivoConexiones = temporal.resolve("config").resolve("conexiones.json").toFile();
    Conexion guardada = new RepositorioConexionesJSON(archivoConexiones).guardar(nuevaConexion());
    assertNotNull(guardada.getId());
    assertTrue(archivoConexiones.isFile(), "conexiones.json debe existir en disco");

    Conexion conexion = new RepositorioConexionesJSON(archivoConexiones)
        .buscarPorId(guardada.getId())
        .orElseThrow(() -> new AssertionError("La conexión guardada no se recuperó"));
    assertEquals(guardada, conexion);
    assertEquals(TipoMotor.SQLITE, conexion.getTipoMotor());
    assertEquals(archivoBd.toString(), conexion.getBasedatos());

    // 2. Apertura y exploración del esquema.
    assertTrue(dao.probar(conexion), "La conexión SQLite debe ser válida");
    try (Connection abierta = dao.abrir(conexion)) {
      assertTrue(abierta.isValid(3));
      ExploradorEsquemas explorador = new ExploradorEsquemas();

      List<Esquema> esquemas = explorador.listarEsquemas(abierta);
      assertEquals(List.of(ESQUEMA_SQLITE), esquemas.stream().map(Esquema::getNombre).toList());

      List<Tabla> tablas = explorador.listarTablas(abierta, ESQUEMA_SQLITE);
      assertTrue(tablas.stream().anyMatch(t -> "productos".equals(t.getNombre())),
          "Debe listar la tabla productos");

      List<ColumnaInfo> columnas = explorador.getColumnas(abierta, ESQUEMA_SQLITE, "productos");
      assertEquals(List.of("id", "nombre", "precio"),
          columnas.stream().map(ColumnaInfo::nombre).toList());
      assertTrue(columnas.get(0).esPrimaryKey(), "id debe ser clave primaria");
      assertFalse(columnas.get(1).nullable(), "nombre es NOT NULL");
    }

    // 3. INSERT y SELECT asíncronos, registrados en el historial.
    HistorialQuerys historial = new HistorialQuerys();

    ResultadoQuery escritura = ejecutarAsync(INSERT, conexion);
    assertEquals(ResultadoQuery.Tipo.ESCRITURA, escritura.getTipo());
    assertEquals(1, escritura.getFilasAfectadas());
    historial.agregar(INSERT, conexion.getNombre(), Math.max(0, escritura.getTiempoMs()), true);

    ResultadoQuery lectura = ejecutarAsync(SELECT_TODO, conexion);
    assertEquals(ResultadoQuery.Tipo.LECTURA, lectura.getTipo());
    assertEquals(List.of("id", "nombre", "precio"), lectura.getColumnas());
    assertEquals(4, lectura.getTotalFilas());
    historial.agregar(SELECT_TODO, conexion.getNombre(), Math.max(0, lectura.getTiempoMs()), true);

    // 4. El historial sobrevive en disco: una instancia nueva lo relee.
    List<EntradaHistorial> enDisco = new HistorialQuerys().obtenerTodos();
    assertEquals(2, enDisco.size());
    assertEquals(INSERT, enDisco.get(0).query());
    assertEquals(SELECT_TODO, enDisco.get(1).query());
    for (EntradaHistorial entrada : enDisco) {
      assertEquals(conexion.getNombre(), entrada.baseDatos());
      assertTrue(entrada.exitosa());
    }

    // 5. Exportación a CSV y JSON.
    Path carpetaSalida = Files.createDirectories(temporal.resolve("salida"));
    File csv = carpetaSalida.resolve("resultado.csv").toFile();
    File json = carpetaSalida.resolve("resultado.json").toFile();
    new ExportadorCSV().exportar(lectura, csv);
    new ExportadorJSON().exportar(lectura, json);

    String csvEsperado = String.join("\n",
        "id,nombre,precio",
        "1,Martillo,25.5",
        "2,\"Clavos, caja\",3.75",
        "3,\"Sierra \"\"Pro\"\"\",",
        "4,Taladro,120.0") + "\n";
    assertEquals(csvEsperado, Files.readString(csv.toPath(), StandardCharsets.UTF_8));

    JsonNode filasJson = new ObjectMapper().readTree(json);
    assertTrue(filasJson.isArray());
    assertEquals(4, filasJson.size());
    assertEquals(1, filasJson.get(0).get("id").asInt());
    assertEquals("Martillo", filasJson.get(0).get("nombre").asText());
    assertEquals(25.5, filasJson.get(0).get("precio").asDouble());
    assertEquals("Clavos, caja", filasJson.get(1).get("nombre").asText());
    assertEquals("Sierra \"Pro\"", filasJson.get(2).get("nombre").asText());
    assertTrue(filasJson.get(2).get("precio").isNull());
    assertEquals("Taladro", filasJson.get(3).get("nombre").asText());
    assertEquals(120.0, filasJson.get(3).get("precio").asDouble());

    // 6. Resultado final en la base de datos, leído con JDBC independiente.
    try (Connection directa = DriverManager.getConnection("jdbc:sqlite:" + archivoBd);
         Statement st = directa.createStatement();
         ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM productos")) {
      assertTrue(rs.next());
      assertEquals(4, rs.getInt(1));
    }
    try (Connection directa = DriverManager.getConnection("jdbc:sqlite:" + archivoBd);
         PreparedStatement ps = directa.prepareStatement(
             "SELECT nombre, precio FROM productos WHERE id = ?")) {
      ps.setInt(1, 4);
      try (ResultSet rs = ps.executeQuery()) {
        assertTrue(rs.next());
        assertEquals("Taladro", rs.getString("nombre"));
        assertEquals(120.0, rs.getDouble("precio"));
      }
    }

    // 7. Liberación limpia de hilos y conexiones.
    esperarSinHilosDeConsulta();
    assertTrue(dao.todasCerradas(), "Quedaron conexiones JDBC sin cerrar");
  }

  @Test
  void consultaFallidaLlegaAOnErrorYSeRegistraComoNoExitosa() throws Exception {
    Conexion conexion = nuevaConexion();
    String sqlInvalido = "SELECT * FROM tabla_inexistente";

    CompletableFuture<Throwable> error = new CompletableFuture<>();
    ejecutorAsync.ejecutar(sqlInvalido, conexion, dao,
        r -> error.completeExceptionally(new AssertionError("La consulta no debía tener éxito")),
        error::complete);
    Throwable causa = error.get(15, TimeUnit.SECONDS);
    assertInstanceOf(ErrorQuery.class, causa);

    HistorialQuerys historial = new HistorialQuerys();
    historial.agregar(sqlInvalido, conexion.getNombre(), 0, false);
    EntradaHistorial ultima = new HistorialQuerys().obtenerUltimo();
    assertNotNull(ultima);
    assertEquals(sqlInvalido, ultima.query());
    assertFalse(ultima.exitosa());

    // El ejecutor se libera tras el fallo y puede volver a usarse.
    ResultadoQuery lectura = ejecutarAsync(SELECT_TODO, conexion);
    assertEquals(3, lectura.getTotalFilas());

    esperarSinHilosDeConsulta();
    assertTrue(dao.todasCerradas(), "Quedaron conexiones JDBC sin cerrar");
  }

  // ------------------------------------------------------------------ utilidades

  private Conexion nuevaConexion() {
    Conexion c = new Conexion("e2e-sqlite", "localhost", 0, archivoBd.toString(),
        "sin-usuario", "sin-clave");
    c.setTipoMotor(TipoMotor.SQLITE);
    return c;
  }

  private void sembrarBaseDeDatos() throws SQLException {
    try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + archivoBd);
         Statement st = c.createStatement()) {
      st.executeUpdate("CREATE TABLE productos ("
          + "id INTEGER PRIMARY KEY, "
          + "nombre TEXT NOT NULL, "
          + "precio REAL)");
      try (PreparedStatement ps = c.prepareStatement(
          "INSERT INTO productos (id, nombre, precio) VALUES (?, ?, ?)")) {
        insertar(ps, 1, "Martillo", 25.5);
        insertar(ps, 2, "Clavos, caja", 3.75);
        insertar(ps, 3, "Sierra \"Pro\"", null);
      }
    }
  }

  private static void insertar(PreparedStatement ps, int id, String nombre, Double precio)
      throws SQLException {
    ps.setInt(1, id);
    ps.setString(2, nombre);
    if (precio == null) {
      ps.setNull(3, java.sql.Types.REAL);
    } else {
      ps.setDouble(3, precio);
    }
    ps.executeUpdate();
  }

  /** Lanza la consulta asíncrona y espera el callback, comprobando que llega al hilo de JavaFX. */
  private ResultadoQuery ejecutarAsync(String sql, Conexion conexion) throws Exception {
    CompletableFuture<ResultadoQuery> futuro = new CompletableFuture<>();
    AtomicBoolean enHiloFx = new AtomicBoolean();
    ejecutorAsync.ejecutar(sql, conexion, dao,
        resultado -> {
          enHiloFx.set(Platform.isFxApplicationThread());
          futuro.complete(resultado);
        },
        futuro::completeExceptionally);
    ResultadoQuery resultado = futuro.get(15, TimeUnit.SECONDS);
    assertTrue(enHiloFx.get(), "onSuccess debe invocarse en el hilo de JavaFX");
    return resultado;
  }

  /** Espera (máx. 5 s) a que ningún hilo siga ejecutando código de EjecutorQueryAsync. */
  private static void esperarSinHilosDeConsulta() throws InterruptedException {
    long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
    List<String> activos;
    do {
      activos = hilosDeConsultaActivos();
      if (activos.isEmpty()) {
        return;
      }
      Thread.sleep(50);
    } while (System.nanoTime() < limite);
    fail("Siguen activos hilos de EjecutorQueryAsync: " + activos);
  }

  private static List<String> hilosDeConsultaActivos() {
    List<String> activos = new ArrayList<>();
    Thread.getAllStackTraces().forEach((hilo, pila) -> {
      for (StackTraceElement marco : pila) {
        if (marco.getClassName().startsWith(PREFIJO_EJECUTOR)) {
          activos.add(hilo.getName());
          break;
        }
      }
    });
    return activos;
  }

  /** DAO SQLite que recuerda cada conexión abierta para verificar que se cerró. */
  private static final class DaoRastreado implements IConexionDAO {

    private final IConexionDAO real = new ConexionDAOSQLite();
    private final List<Connection> abiertas = new CopyOnWriteArrayList<>();

    @Override
    public TipoMotor motor() {
      return real.motor();
    }

    @Override
    public String construirUrl(Conexion conexion) {
      return real.construirUrl(conexion);
    }

    @Override
    public Connection abrir(Conexion conexion) throws ErrorConexion, SQLException {
      Connection c = real.abrir(conexion);
      abiertas.add(c);
      return c;
    }

    @Override
    public List<String> getTablas(String nombreBaseDatos) throws ErrorConexion, SQLException {
      return real.getTablas(nombreBaseDatos);
    }

    @Override
    public boolean probar(Conexion conexion) {
      return real.probar(conexion);
    }

    boolean todasCerradas() {
      if (abiertas.isEmpty()) {
        return false; // el flujo debía haber abierto al menos una
      }
      for (Connection c : abiertas) {
        try {
          if (!c.isClosed()) {
            return false;
          }
        } catch (SQLException e) {
          return false;
        }
      }
      return true;
    }
  }
}
