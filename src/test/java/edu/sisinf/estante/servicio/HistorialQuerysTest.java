package edu.sisinf.chuspadb.servicio;

import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    private static Path archivoHistorial() {
        return ConfiguracionApp.directorioHome().resolve("historial.json");
    }
}
