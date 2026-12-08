package edu.sisinf.chuspadb.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.dao.RepositorioConexionesJSON;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.FavoritoQuery;
import edu.sisinf.chuspadb.modelo.TipoMotor;
import edu.sisinf.chuspadb.servicio.GestorFavoritos;
import edu.sisinf.chuspadb.servicio.HistorialQuerys;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración: persistencia en disco de conexiones y favoritos, y comportamiento del
 * historial y de {@link ConfiguracionApp}. Todo se ejecuta en un {@code @TempDir}; {@code
 * user.home} se redirige a ese directorio y se restaura al terminar.
 */
class HistorialFavoritosPersistenciaTest {

  @TempDir Path directorio;

  private String userHomeOriginal;

  @BeforeEach
  void redirigirHome() {
    userHomeOriginal = System.getProperty("user.home");
    System.setProperty("user.home", directorio.toString());
  }

  @AfterEach
  void restaurarHome() {
    if (userHomeOriginal == null) {
      System.clearProperty("user.home");
    } else {
      System.setProperty("user.home", userHomeOriginal);
    }
  }

  // ---------- ConfiguracionApp ----------

  @Test
  void configuracionAppResuelveArchivosDentroDelHomeTemporal() {
    ConfiguracionApp.asegurarDirectorioHome();

    Path home = ConfiguracionApp.directorioHome();
    assertTrue(Files.isDirectory(home));
    assertTrue(home.startsWith(directorio));
    assertEquals(
        home.resolve("conexiones.json").toAbsolutePath(),
        ConfiguracionApp.archivoConexiones().toPath().toAbsolutePath());
  }

  // ---------- Conexiones ----------

  @Test
  void conexionesSeConservanAlReinstanciarElRepositorio() {
    ConfiguracionApp.asegurarDirectorioHome();
    Path archivo = ConfiguracionApp.archivoConexiones().toPath();

    RepositorioConexionesJSON primero = new RepositorioConexionesJSON(archivo.toFile());
    Conexion guardada = primero.guardar(crearConexion("Produccion"));
    primero.guardar(crearConexion("Desarrollo"));

    RepositorioConexionesJSON segundo = new RepositorioConexionesJSON(archivo.toFile());
    List<Conexion> recargadas = segundo.listar();

    assertTrue(Files.exists(archivo));
    assertEquals(2, recargadas.size());
    Conexion recuperada = segundo.buscarPorId(guardada.getId()).orElseThrow();
    assertEquals("Produccion", recuperada.getNombre());
    assertEquals("localhost", recuperada.getHost());
    assertEquals(5432, recuperada.getPuerto());
    assertEquals(TipoMotor.POSTGRESQL, recuperada.getTipoMotor());
    assertEquals(List.of("local"), recuperada.getEtiquetas());
  }

  @Test
  void conexionesConArchivoInexistenteDevuelveListaVacia() {
    Path archivo = directorio.resolve("no-existe.json");

    List<Conexion> conexiones = new RepositorioConexionesJSON(archivo.toFile()).listar();

    assertTrue(conexiones.isEmpty());
    assertFalse(Files.exists(archivo));
  }

  @Test
  void conexionesConJsonInvalidoLanzaErrorPersistenciaSinModificarElArchivo() throws IOException {
    Path archivo = directorio.resolve("conexiones.json");
    Files.writeString(archivo, "[{ esto no es json", StandardCharsets.UTF_8);

    RepositorioConexionesJSON repositorio = new RepositorioConexionesJSON(archivo.toFile());

    assertThrows(ErrorPersistencia.class, repositorio::listar);
    assertEquals("[{ esto no es json", Files.readString(archivo, StandardCharsets.UTF_8));
  }

  // ---------- Favoritos ----------

  @Test
  void favoritosSeConservanAlCrearUnaNuevaInstancia() {
    LocalDateTime fecha = LocalDateTime.of(2026, 1, 15, 10, 30);
    GestorFavoritos primero = new GestorFavoritos();
    primero.agregar(new FavoritoQuery("Todos los usuarios", "SELECT * FROM usuarios", "MySQL", fecha));

    GestorFavoritos segundo = new GestorFavoritos();
    List<FavoritoQuery> recargados = segundo.obtenerTodos();

    assertEquals(1, recargados.size());
    FavoritoQuery favorito = segundo.buscar("Todos los usuarios");
    assertNotNull(favorito);
    assertEquals("SELECT * FROM usuarios", favorito.sql());
    assertEquals("MySQL", favorito.motor());
    assertEquals(fecha, favorito.fechaCreacion());
    assertTrue(Files.exists(ConfiguracionApp.directorioHome().resolve("favoritos.json")));
  }

  @Test
  void favoritosConArchivoInexistenteIniciaVacio() {
    assertFalse(Files.exists(directorio.resolve(".chuspadb").resolve("favoritos.json")));

    assertTrue(new GestorFavoritos().obtenerTodos().isEmpty());
  }

  @Test
  void favoritosConJsonInvalidoLanzaUncheckedIOException() throws IOException {
    ConfiguracionApp.asegurarDirectorioHome();
    Path archivo = ConfiguracionApp.directorioHome().resolve("favoritos.json");
    Files.writeString(archivo, "{ [ json roto", StandardCharsets.UTF_8);

    assertThrows(UncheckedIOException.class, GestorFavoritos::new);
    assertEquals("{ [ json roto", Files.readString(archivo, StandardCharsets.UTF_8));
  }

  // ---------- Historial ----------

  /**
   * {@link HistorialQuerys} solo guarda en memoria (hasta 50 entradas); no escribe en disco. Este
   * test fija ese comportamiento: las entradas viven en la instancia y una nueva instancia empieza
   * vacía. Si en el futuro se añade persistencia, este test debe actualizarse.
   */
  @Test
  void historialConservaEntradasEnMemoriaPeroNoEscribeEnDisco() throws IOException {
    HistorialQuerys historial = new HistorialQuerys();
    historial.agregar("SELECT 1", "pruebas", 12);
    historial.agregar("SELECT x", "pruebas", 5, false);

    assertEquals(2, historial.obtenerTodos().size());
    assertEquals(1, historial.obtenerSoloExitosas().size());
    assertEquals("SELECT x", historial.obtenerUltimo().query());

    assertTrue(new HistorialQuerys().obtenerTodos().isEmpty());
    try (var archivos = Files.walk(directorio)) {
      assertTrue(archivos.noneMatch(p -> p.getFileName().toString().contains("historial")));
    }
  }

  private static Conexion crearConexion(String nombre) {
    Conexion conexion = new Conexion(nombre, "localhost", 3306, "pruebas", "usuario", "clave");
    // setTipoMotor() reasigna el puerto (3306 para MySQL, null para el resto):
    // se llama primero y el puerto se fija después.
    conexion.setTipoMotor(TipoMotor.POSTGRESQL);
    conexion.setPuerto(5432);
    conexion.setEtiquetas(List.of("local"));
    return conexion;
  }
}