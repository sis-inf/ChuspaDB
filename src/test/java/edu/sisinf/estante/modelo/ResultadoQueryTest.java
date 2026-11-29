package edu.sisinf.chuspadb.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResultadoQueryTest {

    @Test
    void deLecturaDevuelveTipoLecturaConColumnasFilasYTiempo() {
        List<String> columnas = List.of("id");
        List<List<Object>> filas = List.of(List.of(1), List.of(2));

        ResultadoQuery resultado = ResultadoQuery.deLectura(columnas, filas, 12);

        assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
        assertEquals(columnas, resultado.getColumnas());
        assertEquals(filas, resultado.getFilas());
        assertEquals(12, resultado.getTiempoMs());
    }

    @Test
    void deEscrituraDevuelveTipoEscrituraConFilasAfectadasYTiempo() {
        ResultadoQuery resultado = ResultadoQuery.deEscritura(5, 8);

        assertEquals(ResultadoQuery.Tipo.ESCRITURA, resultado.getTipo());
        assertEquals(5, resultado.getFilasAfectadas());
        assertEquals(8, resultado.getTiempoMs());
    }

    @Test
    void deErrorDevuelveTipoErrorConMensaje() {
        ResultadoQuery resultado = ResultadoQuery.deError("fallo", 3);

        assertEquals(ResultadoQuery.Tipo.ERROR, resultado.getTipo());
        assertEquals("fallo", resultado.getMensaje());
    }

    @Test
    void constructorConColumnasCreaLecturaVaciaYCopiaLasColumnas() {
        List<String> columnas = new ArrayList<>(List.of("a", "b"));

        ResultadoQuery resultado = new ResultadoQuery(columnas);
        columnas.add("c");

        assertEquals(ResultadoQuery.Tipo.LECTURA, resultado.getTipo());
        assertTrue(resultado.estaVacio());
        assertEquals(List.of("a", "b"), resultado.getColumnas());
        assertNotSame(columnas, resultado.getColumnas());
    }

    @Test
    void agregarFilaIncrementaTotalFilasYDejaDeEstarVacio() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a", "b"));

        resultado.agregarFila(List.of(1, 2));

        assertEquals(1, resultado.getTotalFilas());
        assertFalse(resultado.estaVacio());
    }

    @Test
    void agregarFilaConTamanoDistintoONullLanzaIllegalArgumentException() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a", "b"));

        assertThrows(IllegalArgumentException.class, () -> resultado.agregarFila(List.of(1)));
        assertThrows(IllegalArgumentException.class, () -> resultado.agregarFila(Arrays.asList(1, 2, 3)));
        assertThrows(IllegalArgumentException.class, () -> resultado.agregarFila(null));
    }

    // ---------- Casos de borde, nulos y excepciones ----------

    @Test
    @DisplayName("Constructor con columnas null lanza NullPointerException")
    void constructorConColumnasNullLanzaNullPointerException() {
        assertThrows(NullPointerException.class, () -> new ResultadoQuery(null));
    }

    @Test
    @DisplayName("deLectura con filas null devuelve lista vacía y total 0")
    void deLecturaConFilasNullDevuelveListaVacia() {
        ResultadoQuery resultado = ResultadoQuery.deLectura(List.of("id"), null, 0);

        assertNotNull(resultado.getFilas());
        assertTrue(resultado.getFilas().isEmpty());
        assertTrue(resultado.estaVacio());
        assertEquals(0, resultado.getTotalFilas());
    }

    @Test
    @DisplayName("deLectura copia la lista de filas recibida")
    void deLecturaCopiaLaListaDeFilas() {
        List<List<Object>> filas = new ArrayList<>();
        filas.add(List.of(1));

        ResultadoQuery resultado = ResultadoQuery.deLectura(List.of("id"), filas, 1);
        filas.add(List.of(2));

        assertEquals(1, resultado.getFilas().size());
        assertEquals(1, resultado.getTotalFilas());
        assertNotSame(filas, resultado.getFilas());
    }

    @Test
    @DisplayName("deLectura con filas vacías marca el resultado como vacío")
    void deLecturaConFilasVaciasEstaVacio() {
        ResultadoQuery resultado = ResultadoQuery.deLectura(List.of("id"), Collections.emptyList(), 5);

        assertTrue(resultado.estaVacio());
        assertEquals(0, resultado.getTotalFilas());
    }

    @Test
    @DisplayName("deError acepta mensaje null sin lanzar excepción")
    void deErrorConMensajeNullNoLanzaExcepcion() {
        ResultadoQuery resultado = assertDoesNotThrow(() -> ResultadoQuery.deError(null, 0));

        assertEquals(ResultadoQuery.Tipo.ERROR, resultado.getTipo());
        assertNull(resultado.getMensaje());
    }

    @Test
    @DisplayName("deError no tiene columnas, filas ni filas afectadas")
    void deErrorNoTieneDatos() {
        ResultadoQuery resultado = ResultadoQuery.deError("fallo", 7);

        assertNotNull(resultado.getColumnas());
        assertTrue(resultado.getColumnas().isEmpty());
        assertTrue(resultado.estaVacio());
        assertEquals(0, resultado.getFilasAfectadas());
        assertEquals(7, resultado.getTiempoMs());
    }

    @Test
    @DisplayName("deEscritura no tiene columnas, filas ni mensaje")
    void deEscrituraNoTieneColumnasNiMensaje() {
        ResultadoQuery resultado = ResultadoQuery.deEscritura(0, 0);

        assertTrue(resultado.getColumnas().isEmpty());
        assertTrue(resultado.estaVacio());
        assertNull(resultado.getMensaje());
        assertEquals(0, resultado.getFilasAfectadas());
    }

    @Test
    @DisplayName("Tiempo de ejecución en valores límite se conserva")
    void tiempoEnValoresLimiteSeConserva() {
        assertEquals(0L, ResultadoQuery.deEscritura(1, 0).getTiempoMs());
        assertEquals(Long.MAX_VALUE, ResultadoQuery.deEscritura(1, Long.MAX_VALUE).getTiempoMs());
        assertEquals(Long.MAX_VALUE, ResultadoQuery.deError("x", Long.MAX_VALUE).getTiempoMs());
    }

    @Test
    @DisplayName("Filas afectadas en valor máximo se conserva")
    void filasAfectadasEnValorMaximo() {
        assertEquals(Integer.MAX_VALUE, ResultadoQuery.deEscritura(Integer.MAX_VALUE, 1).getFilasAfectadas());
    }

    @Test
    @DisplayName("agregarFila acepta valores null dentro de la fila")
    void agregarFilaAceptaValoresNullDentroDeLaFila() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a", "b"));

        assertDoesNotThrow(() -> resultado.agregarFila(Arrays.asList(null, null)));
        assertEquals(1, resultado.getTotalFilas());
        assertNull(resultado.getFilas().get(0).get(0));
    }

    @Test
    @DisplayName("agregarFila copia la fila recibida")
    void agregarFilaCopiaLaFila() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a"));
        List<Object> fila = new ArrayList<>(List.of(1));

        resultado.agregarFila(fila);
        fila.set(0, 99);

        assertEquals(1, resultado.getFilas().get(0).get(0));
    }

    @Test
    @DisplayName("agregarFila fallida no modifica el resultado")
    void agregarFilaFallidaNoModificaElResultado() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a", "b"));

        assertThrows(IllegalArgumentException.class, () -> resultado.agregarFila(List.of(1)));

        assertEquals(0, resultado.getTotalFilas());
        assertTrue(resultado.estaVacio());
    }

    @Test
    @DisplayName("Mensaje de excepción indica tamaños de fila y columnas")
    void mensajeDeExcepcionIndicaTamanos() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a", "b"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> resultado.agregarFila(List.of(1)));
        assertTrue(ex.getMessage().contains("(1)"));
        assertTrue(ex.getMessage().contains("(2)"));

        IllegalArgumentException exNull = assertThrows(IllegalArgumentException.class,
            () -> resultado.agregarFila(null));
        assertTrue(exNull.getMessage().contains("null"));
    }

    @Test
    @DisplayName("Sin columnas solo se aceptan filas vacías")
    void sinColumnasSoloAceptaFilasVacias() {
        ResultadoQuery resultado = new ResultadoQuery(Collections.emptyList());

        assertDoesNotThrow(() -> resultado.agregarFila(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> resultado.agregarFila(List.of(1)));
        assertEquals(1, resultado.getTotalFilas());
    }

    @Test
    @DisplayName("Agregar varias filas acumula el total correctamente")
    void agregarVariasFilasAcumulaTotal() {
        ResultadoQuery resultado = new ResultadoQuery(List.of("a"));

        for (int i = 0; i < 100; i++) {
            resultado.agregarFila(List.of(i));
        }

        assertEquals(100, resultado.getTotalFilas());
        assertEquals(100, resultado.getFilas().size());
    }
}
