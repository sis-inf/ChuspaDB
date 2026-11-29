package edu.sisinf.chuspadb.modelo;

import edu.sisinf.chuspadb.modelo.EntradaHistorial;
import org.junit.jupiter.api.Test;

import java.util.Objects;
import static org.junit.jupiter.api.Assertions.*;

class EntradaHistorialTest {

    @Test
    void debeExponerTodosLosValoresDelRegistro() {
        EntradaHistorial entrada = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);

        assertNotNull(entrada);
        assertEquals(1000L, entrada.timestamp());
        assertEquals("SELECT 1", entrada.query());
        assertEquals("demo", entrada.baseDatos());
        assertEquals(25L, entrada.duracionMs());
        assertTrue(entrada.exitosa());
    }

    @Test
    void dosInstanciasConLosMismosValoresDebenSerIguales() {
        EntradaHistorial primera = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);
        EntradaHistorial segunda = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);

        assertNotNull(primera);
        assertNotNull(segunda);
        assertEquals(primera, segunda);
        assertEquals(primera.hashCode(), segunda.hashCode());
    }

    @Test
    void debeDistinguirInstanciasConDiferenteResultado() {
        EntradaHistorial primera = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);
        EntradaHistorial segunda = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, false);

        assertNotEquals(primera, segunda);
        assertFalse(segunda.exitosa());
    }

    @Test
    void toStringDebeContenerQueryYBaseDeDatos() {
        EntradaHistorial entrada = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);

        String representacion = entrada.toString();
        assertNotNull(representacion);
        assertTrue(entrada.toString().contains("SELECT 1"));
        assertTrue(entrada.toString().contains("demo"));
    }

    @Test
    void debeAceptarQueryNulaSinLanzarExcepcion() {
        EntradaHistorial entrada = assertDoesNotThrow(
                () -> new EntradaHistorial(
                        1000L, null, "demo", 25L, true));

        assertNotNull(entrada);
        assertNull(entrada.query());
        assertEquals("demo", entrada.baseDatos());
    }

    @Test
    void debeAceptarBaseDatosNulaYMantenerConsistencia() {
        EntradaHistorial entrada = assertDoesNotThrow(
                () -> new EntradaHistorial(
                        2500L, "SELECT NOW()", null, 12L, true));

        assertNotNull(entrada);
        assertEquals(2500L, entrada.timestamp());
        assertEquals("SELECT NOW()", entrada.query());
        assertNull(entrada.baseDatos());
        assertNotNull(entrada.toString());
    }

    @Test
    void debeManejarValoresLimiteDeTiempoYDuracion() {
        EntradaHistorial minimo = new EntradaHistorial(
                0L, "", "", 0L, false);
        EntradaHistorial maximo = new EntradaHistorial(
                Long.MAX_VALUE, "SELECT * FROM usuarios", "prod", Long.MAX_VALUE, true);

        assertNotNull(minimo);
        assertEquals(0L, minimo.timestamp());
        assertEquals(0L, minimo.duracionMs());
        assertEquals("", minimo.query());
        assertEquals("", minimo.baseDatos());

        assertNotNull(maximo);
        assertEquals(Long.MAX_VALUE, maximo.timestamp());
        assertEquals(Long.MAX_VALUE, maximo.duracionMs());
        assertNotEquals(minimo, maximo);
    }

    @Test
    void debeDetectarDiferenciasEnCualquierCampoDelRegistro() {
        EntradaHistorial base = new EntradaHistorial(
                1000L, "SELECT 1", "demo", 25L, true);

        assertNotEquals(base, new EntradaHistorial(2000L, "SELECT 1", "demo", 25L, true));
        assertNotEquals(base, new EntradaHistorial(1000L, "SELECT 2", "demo", 25L, true));
        assertNotEquals(base, new EntradaHistorial(1000L, "SELECT 1", "otra_bd", 25L, true));
        assertNotEquals(base, new EntradaHistorial(1000L, "SELECT 1", "demo", 99L, true));
        assertNotEquals(base, null);
        assertNotEquals(base, "cadena_no_valida");
    }

    @Test
    void debeLanzarExcepcionAlExigirCamposObligatoriosCuandoSonNulos() {
        EntradaHistorial entradaInvalida = new EntradaHistorial(
                1000L, null, null, -1L, false);

        assertNotNull(entradaInvalida);
        assertEquals(-1L, entradaInvalida.duracionMs());
        assertThrows(NullPointerException.class,
                () -> Objects.requireNonNull(entradaInvalida.query(), "La query no debe ser nula"));
        assertThrows(NullPointerException.class,
                () -> Objects.requireNonNull(entradaInvalida.baseDatos(), "La base de datos no debe ser nula"));
    }
}
