package edu.sisinf.chuspadb.servicio;

import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.modelo.EntradaHistorial;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistorialQuerysTest {

    @TempDir
    Path directorio;

    private String homeOriginal;
    private HistorialQuerys historial;

    @BeforeEach
    void preparar() {
        homeOriginal = System.getProperty("user.home");
        System.setProperty("user.home", directorio.toString());
        historial = new HistorialQuerys();
    }

    @AfterEach
    void restaurarHome() {
        if (homeOriginal == null) {
            System.clearProperty("user.home");
        } else {
            System.setProperty("user.home", homeOriginal);
        }
    }

    @Test
    void archivoInexistenteIniciaVacio() {
        assertTrue(historial.obtenerTodos().isEmpty());
        assertNull(historial.obtenerUltimo());
        assertFalse(Files.exists(archivoHistorial()));
    }

    @Test
    void entradasSeRecarganEnNuevaInstancia() {
        historial.agregar("SELECT 1", "sqlite", 12);
        historial.agregar("SELECT * FROM usuarios", "mysql", 5, false);

        HistorialQuerys recargado = new HistorialQuerys();

        assertTrue(Files.isRegularFile(archivoHistorial()));
        assertEquals(2, recargado.obtenerTodos().size());
        assertEquals("SELECT 1", recargado.obtenerTodos().get(0).query());
        assertEquals("SELECT * FROM usuarios", recargado.obtenerUltimo().query());
        assertFalse(recargado.obtenerUltimo().exitosa());
        assertEquals(1, recargado.obtenerSoloExitosas().size());
        assertEquals(1, recargado.obtenerPorBaseDatos("SQLITE").size());
    }

    @Test
    void despuesDe51EntradasConservaLas50MasRecientesEnDisco() {
        for (int i = 1; i <= 51; i++) {
            historial.agregar("SELECT " + i, "test", 0);
        }

        HistorialQuerys recargado = new HistorialQuerys();
        assertEquals(50, recargado.obtenerTodos().size());
        assertEquals("SELECT 2", recargado.obtenerTodos().get(0).query());
        assertEquals("SELECT 51", recargado.obtenerUltimo().query());
    }

    @Test
    void limpiarVaciaMemoriaYDisco() throws IOException {
        historial.agregar("SELECT 1", "test", 0);
        historial.limpiar();

        assertTrue(historial.obtenerTodos().isEmpty());
        assertTrue(new HistorialQuerys().obtenerTodos().isEmpty());
        assertEquals("[]", Files.readString(archivoHistorial(), StandardCharsets.UTF_8));
    }

    @Test
    void jsonInvalidoNoSeSobrescribe() throws IOException {
        Files.createDirectories(archivoHistorial().getParent());
        Files.writeString(archivoHistorial(), "[{ json roto", StandardCharsets.UTF_8);

        assertThrows(ErrorPersistencia.class, HistorialQuerys::new);
        assertEquals("[{ json roto", Files.readString(archivoHistorial(), StandardCharsets.UTF_8));
    }

    @Test
    void errorDeEscrituraConservaMemoriaYArchivo() throws IOException {
        historial.agregar("SELECT 1", "test", 0);
        String original = Files.readString(archivoHistorial(), StandardCharsets.UTF_8);
        // Un directorio no vacío en la ruta destino fuerza un error de escritura reproducible.
        Files.delete(archivoHistorial());
        Files.createDirectory(archivoHistorial());
        Files.writeString(archivoHistorial().resolve("sentinel"), original, StandardCharsets.UTF_8);

        assertThrows(ErrorPersistencia.class, () -> historial.agregar("SELECT 2", "test", 0));
        assertEquals(1, historial.obtenerTodos().size());
        assertEquals("SELECT 1", historial.obtenerUltimo().query());
        assertEquals(original, Files.readString(archivoHistorial().resolve("sentinel"), StandardCharsets.UTF_8));
    }
    @Test
    void agregarConQueryNulaLanzaExcepcion() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> historial.agregar(null, "test", 0L));

        assertEquals("La sentencia SQL (query) no puede ser nula ni estar vacía.", error.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> historial.agregar(null, "test", 0L, false));
    }

    @Test
    void agregarConQueryEnBlancoLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class,
                () -> historial.agregar("   ", "test", 0L));
        assertThrows(IllegalArgumentException.class,
                () -> historial.agregar("", "test", 0L));
        assertTrue(historial.obtenerTodos().isEmpty());
    }

    @Test
    void agregarConBaseDatosNulaLanzaExcepcion() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> historial.agregar("SELECT 1", null, 0L));

        assertEquals("El nombre de la base de datos no puede ser nulo ni estar vacío.", error.getMessage());
        assertTrue(historial.obtenerTodos().isEmpty());
    }

    @Test
    void agregarConBaseDatosEnBlancoLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class,
                () -> historial.agregar("SELECT 1", "   ", 0L));
        assertThrows(IllegalArgumentException.class,
                () -> historial.agregar("SELECT 1", "", 0L, true));
        assertTrue(historial.obtenerTodos().isEmpty());
    }

    @Test
    void agregarConDuracionNegativaLanzaExcepcion() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> historial.agregar("SELECT 1", "test", -1L));

        assertEquals("La duración en milisegundos no puede ser negativa.", error.getMessage());
        assertTrue(historial.obtenerTodos().isEmpty());
        assertNull(historial.obtenerUltimo());
    }

    @Test
    void agregarConDuracionCeroSeAcepta() {
        historial.agregar("SELECT 1", "test", 0L);

        assertEquals(1, historial.obtenerTodos().size());
        assertEquals(0L, historial.obtenerUltimo().duracionMs());
    }

    @Test
    void agregarSinIndicadorMarcaExitosa() {
        historial.agregar("SELECT 1", "test", 5L);

        assertTrue(historial.obtenerUltimo().exitosa());
    }

    @Test
    void agregarConExitosaFalsaRegistraFallo() {
        historial.agregar("SELECT 1", "test", 5L, false);

        assertFalse(historial.obtenerUltimo().exitosa());
    }

    @Test
    void agregarRecortaEspacios() {
        historial.agregar("  SELECT 1  ", "  prod  ", 5L);

        EntradaHistorial ultima = historial.obtenerUltimo();
        assertEquals("SELECT 1", ultima.query());
        assertEquals("prod", ultima.baseDatos());
        assertEquals(5L, ultima.duracionMs());
    }

    @Test
    void agregarRegistraTimestampActual() {
        long antes = System.currentTimeMillis();
        historial.agregar("SELECT 1", "test", 0L);
        long despues = System.currentTimeMillis();

        long timestamp = historial.obtenerUltimo().timestamp();
        assertTrue(timestamp >= antes && timestamp <= despues);
    }

    @Test
    void conExactamente50EntradasNoSeDescartaNinguna() {
        for (int i = 1; i <= 50; i++) {
            historial.agregar("SELECT " + i + " FROM tabla", "test", 0L);
        }

        List<EntradaHistorial> todas = historial.obtenerTodos();
        assertEquals(50, todas.size());
        assertEquals("SELECT 1 FROM tabla", todas.get(0).query());
    }

    @Test
    void con51EntradasSeDescartaLaMasAntigua() {
        for (int i = 1; i <= 51; i++) {
            historial.agregar("SELECT " + i + " FROM tabla", "test", 0L);
        }

        List<EntradaHistorial> todas = historial.obtenerTodos();
        assertEquals("SELECT 2 FROM tabla", todas.get(0).query());
        assertEquals("SELECT 51 FROM tabla", todas.get(49).query());
        assertEquals("SELECT 51 FROM tabla", historial.obtenerUltimo().query());
    }

    @Test
    void con100EntradasSeConservanLasUltimas50() {
        for (int i = 1; i <= 100; i++) {
            historial.agregar("SELECT " + i + " FROM tabla", "test", 0L);
        }

        List<EntradaHistorial> todas = historial.obtenerTodos();
        assertEquals(50, todas.size());
        assertEquals("SELECT 51 FROM tabla", todas.get(0).query());
        assertEquals("SELECT 100 FROM tabla", todas.get(49).query());
    }

    @Test
    void obtenerTodosConHistorialVacioRetornaListaVacia() {
        List<EntradaHistorial> todas = historial.obtenerTodos();

        assertNotNull(todas);
        assertTrue(todas.isEmpty());
    }

    @Test
    void obtenerTodosRetornaEnOrdenCronologico() {
        historial.agregar("SELECT 1", "test", 0L);
        historial.agregar("SELECT 2", "test", 0L);
        historial.agregar("SELECT 3", "test", 0L);

        List<EntradaHistorial> todas = historial.obtenerTodos();
        assertEquals(3, todas.size());
        assertEquals("SELECT 1", todas.get(0).query());
        assertEquals("SELECT 2", todas.get(1).query());
        assertEquals("SELECT 3", todas.get(2).query());
    }

    @Test
    void obtenerTodosRetornaUnaCopia() {
        historial.agregar("SELECT 1", "test", 0L);

        List<EntradaHistorial> copia = historial.obtenerTodos();
        copia.clear();

        assertEquals(1, historial.obtenerTodos().size());
    }

    @Test
    void obtenerUltimoNoEliminaLaEntrada() {
        historial.agregar("SELECT 1", "test", 0L);

        EntradaHistorial primera = historial.obtenerUltimo();
        EntradaHistorial segunda = historial.obtenerUltimo();

        assertEquals(primera, segunda);
        assertEquals(1, historial.obtenerTodos().size());
    }

    @Test
    void limpiarConHistorialVacioNoLanzaExcepcion() {
        assertDoesNotThrow(() -> historial.limpiar());

        assertTrue(historial.obtenerTodos().isEmpty());
    }

    @Test
    void despuesDeLimpiarSePuedeAgregarDeNuevo() {
        historial.agregar("SELECT 1", "test", 0L);
        historial.limpiar();

        assertNull(historial.obtenerUltimo());

        historial.agregar("SELECT 2", "test", 0L);

        assertEquals(1, historial.obtenerTodos().size());
        assertEquals("SELECT 2", historial.obtenerUltimo().query());
    }

    @Test
    void obtenerPorBaseDatosConNombreNuloLanzaExcepcion() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> historial.obtenerPorBaseDatos(null));

        assertEquals("El nombre de la base de datos a filtrar no puede ser nulo ni estar vacío.",
                error.getMessage());
    }

    @Test
    void obtenerPorBaseDatosConNombreEnBlancoLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class,
                () -> historial.obtenerPorBaseDatos("   "));
        assertThrows(IllegalArgumentException.class,
                () -> historial.obtenerPorBaseDatos(""));
    }

    @Test
    void obtenerPorBaseDatosIgnoraMayusculas() {
        historial.agregar("SELECT a", "Produccion", 1L);
        historial.agregar("SELECT b", "desarrollo", 1L);
        historial.agregar("SELECT c", "PRODUCCION", 1L);

        List<EntradaHistorial> filtradas = historial.obtenerPorBaseDatos("produccion");

        assertEquals(2, filtradas.size());
        assertEquals("SELECT a", filtradas.get(0).query());
        assertEquals("SELECT c", filtradas.get(1).query());
    }

    @Test
    void obtenerPorBaseDatosRecortaEspacios() {
        historial.agregar("SELECT a", "Produccion", 1L);
        historial.agregar("SELECT b", "desarrollo", 1L);

        List<EntradaHistorial> filtradas = historial.obtenerPorBaseDatos("  desarrollo  ");

        assertEquals(1, filtradas.size());
        assertEquals("SELECT b", filtradas.get(0).query());
    }

    @Test
    void obtenerPorBaseDatosSinCoincidenciasRetornaListaVacia() {
        assertTrue(historial.obtenerPorBaseDatos("inexistente").isEmpty());

        historial.agregar("SELECT a", "Produccion", 1L);

        assertTrue(historial.obtenerPorBaseDatos("inexistente").isEmpty());
    }

    @Test
    void obtenerSoloExitosasFiltraLasFallidas() {
        historial.agregar("SELECT 1", "test", 1L);
        historial.agregar("SELECT 2", "test", 1L, false);
        historial.agregar("SELECT 3", "test", 1L, true);

        List<EntradaHistorial> exitosas = historial.obtenerSoloExitosas();

        assertEquals(2, exitosas.size());
        assertEquals("SELECT 1", exitosas.get(0).query());
        assertEquals("SELECT 3", exitosas.get(1).query());
        assertTrue(exitosas.stream().allMatch(EntradaHistorial::exitosa));
    }

    @Test
    void obtenerSoloExitosasSinExitosasRetornaListaVacia() {
        assertTrue(historial.obtenerSoloExitosas().isEmpty());

        historial.agregar("SELECT 1", "test", 1L, false);
        historial.agregar("SELECT 2", "test", 1L, false);

        assertTrue(historial.obtenerSoloExitosas().isEmpty());
    }

    private static Path archivoHistorial() {
        return ConfiguracionApp.directorioHome().resolve("historial.json");
    }
}
