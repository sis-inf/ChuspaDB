package edu.sisinf.chuspadb.servicio;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExportadorJSONTest {

    @TempDir
    Path directorioTemp;

    private final ExportadorJSON exportador = new ExportadorJSON();
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @Test
    void exportar_generaJsonValidoYParseable() throws Exception {

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id", "nombre"),
                List.of(
                        List.of(1, "Ana"),
                        List.of(2, "Luis")
                ),
                10
        );

        File archivo = directorioTemp.resolve("resultado.json").toFile();
        exportador.exportar(resultado, archivo);

        JsonNode root = mapper.readTree(archivo);

        assertTrue(root.isArray());
        assertEquals(2, root.size());

        assertEquals(1, root.get(0).get("id").asInt());
        assertEquals("Ana", root.get(0).get("nombre").asText());

        assertEquals(2, root.get(1).get("id").asInt());
        assertEquals("Luis", root.get(1).get("nombre").asText());
    }

    @Test
    void exportar_conservaEstructuraEsperada() throws Exception {

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("codigo", "activo"),
                List.of(List.of(100, true)),
                5
        );

        File archivo = directorioTemp.resolve("estructura.json").toFile();
        exportador.exportar(resultado, archivo);

        JsonNode root = mapper.readTree(archivo);

        assertEquals(1, root.size());

        JsonNode fila = root.get(0);

        assertTrue(fila.has("codigo"));
        assertTrue(fila.has("activo"));

        assertTrue(fila.get("codigo").isNumber());
        assertEquals(100, fila.get("codigo").asInt());

        assertTrue(fila.get("activo").isBoolean());
        assertTrue(fila.get("activo").asBoolean());
    }

    @Test
    void exportar_debeSerializarNumerosSinComillas() throws Exception {

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("entero", "decimal"),
                List.of(List.of(150, 25.75)),
                5
        );

        File archivo = directorioTemp.resolve("numeros.json").toFile();
        exportador.exportar(resultado, archivo);

        JsonNode root = mapper.readTree(archivo);
        JsonNode fila = root.get(0);

        assertTrue(fila.get("entero").isNumber());
        assertEquals(150, fila.get("entero").asInt());

        assertTrue(fila.get("decimal").isNumber());
        assertEquals(25.75, fila.get("decimal").asDouble(), 0.001);
    }

    @Test
    void exportar_debeSerializarValoresNulosComoNull() throws Exception {

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id", "nombre"),
                List.of(Arrays.asList(1, null)),
                5
        );

        File archivo = directorioTemp.resolve("nulos.json").toFile();
        exportador.exportar(resultado, archivo);

        JsonNode root = mapper.readTree(archivo);
        JsonNode fila = root.get(0);

        assertTrue(fila.get("id").isNumber());
        assertEquals(1, fila.get("id").asInt());

        assertTrue(fila.get("nombre").isNull());
    }

    // ---------- Tipos de datos complejos ----------

    private JsonNode exportarYLeer(ResultadoQuery resultado, String nombre) throws IOException {
        File archivo = directorioTemp.resolve(nombre).toFile();
        exportador.exportar(resultado, archivo);
        return mapper.readTree(archivo);
    }

    @Test
    @DisplayName("BigDecimal, BigInteger y Long se exportan como números exactos")
    void exportar_numerosGrandesSeConservanExactos() throws Exception {
        BigDecimal decimal = new BigDecimal("12345678901234567890.123456789");
        BigInteger entero = new BigInteger("98765432109876543210");

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("decimal", "entero", "largo"),
                List.of(List.of(decimal, entero, Long.MAX_VALUE)),
                1
        );

        JsonNode fila = exportarYLeer(resultado, "grandes.json").get(0);

        assertTrue(fila.get("decimal").isNumber());
        assertEquals(0, decimal.compareTo(fila.get("decimal").decimalValue()));
        assertTrue(fila.get("entero").isNumber());
        assertEquals(entero, fila.get("entero").bigIntegerValue());
        assertEquals(Long.MAX_VALUE, fila.get("largo").asLong());
    }

    @Test
    @DisplayName("Números negativos y cero se exportan correctamente")
    void exportar_negativosYCero() throws Exception {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("neg", "cero", "negDecimal"),
                List.of(List.of(-42, 0, -0.5)),
                1
        );

        JsonNode fila = exportarYLeer(resultado, "negativos.json").get(0);

        assertEquals(-42, fila.get("neg").asInt());
        assertEquals(0, fila.get("cero").asInt());
        assertEquals(-0.5, fila.get("negDecimal").asDouble(), 0.0001);
    }

    @Test
    @DisplayName("NaN e Infinito (Double y Float) se exportan como null")
    void exportar_nanEInfinitoComoNull() throws Exception {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("dNaN", "dInf", "dNegInf", "fNaN", "fInf"),
                List.of(List.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                        Float.NaN, Float.POSITIVE_INFINITY)),
                1
        );

        JsonNode fila = exportarYLeer(resultado, "nan.json").get(0);

        assertTrue(fila.get("dNaN").isNull());
        assertTrue(fila.get("dInf").isNull());
        assertTrue(fila.get("dNegInf").isNull());
        assertTrue(fila.get("fNaN").isNull());
        assertTrue(fila.get("fInf").isNull());
    }

    @Test
    @DisplayName("Booleanos false se exportan sin comillas")
    void exportar_booleanoFalse() throws Exception {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("activo"), List.of(List.of(false)), 1);

        JsonNode valor = exportarYLeer(resultado, "bool.json").get(0).get("activo");

        assertTrue(valor.isBoolean());
        assertFalse(valor.asBoolean());
    }

    @Test
    @DisplayName("Fechas, UUID y otros objetos se exportan como texto usando toString")
    void exportar_objetosComoTexto() throws Exception {
        LocalDate fecha = LocalDate.of(2026, 11, 29);
        LocalDateTime fechaHora = LocalDateTime.of(2026, 11, 29, 12, 30, 15);
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("fecha", "fechaHora", "uuid", "letra"),
                List.of(List.of(fecha, fechaHora, uuid, 'x')),
                1
        );

        JsonNode fila = exportarYLeer(resultado, "objetos.json").get(0);

        assertTrue(fila.get("fecha").isTextual());
        assertEquals("2026-11-29", fila.get("fecha").asText());
        assertEquals(fechaHora.toString(), fila.get("fechaHora").asText());
        assertEquals(uuid.toString(), fila.get("uuid").asText());
        assertEquals("x", fila.get("letra").asText());
    }

    @Test
    @DisplayName("Listas y mapas anidados se exportan como texto, no como estructuras JSON")
    void exportar_coleccionesAnidadasComoTexto() throws Exception {
        List<Integer> lista = List.of(1, 2, 3);
        Map<String, Integer> mapa = Map.of("k", 1);

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("lista", "mapa"),
                List.of(List.of(lista, mapa)),
                1
        );

        JsonNode fila = exportarYLeer(resultado, "anidados.json").get(0);

        assertTrue(fila.get("lista").isTextual());
        assertEquals(lista.toString(), fila.get("lista").asText());
        assertTrue(fila.get("mapa").isTextual());
        assertEquals(mapa.toString(), fila.get("mapa").asText());
    }

    @Test
    @DisplayName("Comillas, barras y saltos de línea se escapan correctamente")
    void exportar_escapaCaracteresEspeciales() throws Exception {
        String texto = "Dijo \"hola\"\\ruta\nlinea2\r\tfin";

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("texto"), List.of(List.of(texto)), 1);

        JsonNode fila = exportarYLeer(resultado, "escape.json").get(0);

        assertEquals(texto, fila.get("texto").asText());
    }

    @Test
    @DisplayName("Caracteres de control se escapan como \\u00XX")
    void exportar_escapaCaracteresDeControl() throws Exception {
        String texto = "a\u0001b\u001Fc";

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("ctrl"), List.of(List.of(texto)), 1);

        File archivo = directorioTemp.resolve("control.json").toFile();
        exportador.exportar(resultado, archivo);

        String contenido = Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
        assertTrue(contenido.contains("\\u0001"));
        assertTrue(contenido.contains("\\u001f"));
        assertEquals(texto, mapper.readTree(archivo).get(0).get("ctrl").asText());
    }

    @Test
    @DisplayName("Texto Unicode (acentos, ñ, emojis) se conserva en UTF-8")
    void exportar_conservaUnicode() throws Exception {
        String texto = "Año, canción, 日本語, 😀";

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("unicode"), List.of(List.of(texto)), 1);

        JsonNode fila = exportarYLeer(resultado, "unicode.json").get(0);

        assertEquals(texto, fila.get("unicode").asText());
    }

    @Test
    @DisplayName("Nombres de columna con caracteres especiales se escapan")
    void exportar_escapaNombresDeColumna() throws Exception {
        String columna = "col \"rara\"\n";

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of(columna), List.of(List.of(1)), 1);

        JsonNode fila = exportarYLeer(resultado, "columnas.json").get(0);

        assertTrue(fila.has(columna));
        assertEquals(1, fila.get(columna).asInt());
    }

    @Test
    @DisplayName("Cadena vacía se exporta como texto vacío, no como null")
    void exportar_cadenaVacia() throws Exception {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("vacio"), List.of(List.of("")), 1);

        JsonNode valor = exportarYLeer(resultado, "vacio.json").get(0).get("vacio");

        assertTrue(valor.isTextual());
        assertEquals("", valor.asText());
    }

    @Test
    @DisplayName("Resultado sin filas genera un array JSON vacío")
    void exportar_sinFilasGeneraArrayVacio() throws Exception {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id"), Collections.emptyList(), 1);

        JsonNode root = exportarYLeer(resultado, "sinfilas.json");

        assertTrue(root.isArray());
        assertEquals(0, root.size());
    }

    @Test
    @DisplayName("Si el archivo ya existe se sobreescribe")
    void exportar_sobreescribeArchivoExistente() throws Exception {
        File archivo = directorioTemp.resolve("existente.json").toFile();
        Files.writeString(archivo.toPath(), "contenido viejo que no es JSON");

        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id"), List.of(List.of(7)), 1);
        exportador.exportar(resultado, archivo);

        JsonNode root = mapper.readTree(archivo);
        assertEquals(1, root.size());
        assertEquals(7, root.get(0).get("id").asInt());
    }

    // ---------- Manejo de excepciones ----------

    @Test
    @DisplayName("Resultado null lanza ErrorPersistencia")
    void exportar_resultadoNullLanzaError() {
        File archivo = directorioTemp.resolve("x.json").toFile();

        ErrorPersistencia ex = assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(null, archivo));
        assertTrue(ex.getMessage().contains("resultado"));
        assertFalse(archivo.exists());
    }

    @Test
    @DisplayName("Archivo null lanza ErrorPersistencia")
    void exportar_archivoNullLanzaError() {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id"), List.of(List.of(1)), 1);

        ErrorPersistencia ex = assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(resultado, null));
        assertTrue(ex.getMessage().contains("archivo"));
    }

    @Test
    @DisplayName("Resultados de escritura y de error no se pueden exportar")
    void exportar_tipoNoLecturaLanzaError() {
        File archivo = directorioTemp.resolve("tipo.json").toFile();

        assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(ResultadoQuery.deEscritura(3, 1), archivo));
        assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(ResultadoQuery.deError("fallo", 1), archivo));
        assertFalse(archivo.exists());
    }

    @Test
    @DisplayName("Fila con distinta cantidad de elementos que columnas lanza ErrorPersistencia")
    void exportar_filaConTamanoDistintoLanzaError() {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("a", "b"), List.of(List.of(1)), 1);
        File archivo = directorioTemp.resolve("tamano.json").toFile();

        assertThrows(ErrorPersistencia.class, () -> exportador.exportar(resultado, archivo));
        assertFalse(archivo.exists());
    }

    @Test
    @DisplayName("Columnas nulas (mock) lanzan ErrorPersistencia")
    void exportar_columnasNulasLanzaError() {
        ResultadoQuery resultado = mock(ResultadoQuery.class);
        when(resultado.getTipo()).thenReturn(ResultadoQuery.Tipo.LECTURA);
        when(resultado.getColumnas()).thenReturn(null);
        when(resultado.getFilas()).thenReturn(Collections.emptyList());

        assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(resultado, directorioTemp.resolve("m1.json").toFile()));
    }

    @Test
    @DisplayName("Nombre de columna null (mock) lanza ErrorPersistencia")
    void exportar_nombreColumnaNullLanzaError() {
        ResultadoQuery resultado = mock(ResultadoQuery.class);
        when(resultado.getTipo()).thenReturn(ResultadoQuery.Tipo.LECTURA);
        when(resultado.getColumnas()).thenReturn(Arrays.asList("id", null));
        when(resultado.getFilas()).thenReturn(Collections.emptyList());

        assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(resultado, directorioTemp.resolve("m2.json").toFile()));
    }

    @Test
    @DisplayName("Fila null (mock) lanza ErrorPersistencia")
    void exportar_filaNullLanzaError() {
        ResultadoQuery resultado = mock(ResultadoQuery.class);
        when(resultado.getTipo()).thenReturn(ResultadoQuery.Tipo.LECTURA);
        when(resultado.getColumnas()).thenReturn(List.of("id"));
        when(resultado.getFilas()).thenReturn(Collections.singletonList(null));

        assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(resultado, directorioTemp.resolve("m3.json").toFile()));
    }

    @Test
    @DisplayName("Error de E/S (destino es un directorio) se envuelve en ErrorPersistencia")
    void exportar_errorDeEntradaSalidaSeEnvuelve() {
        ResultadoQuery resultado = ResultadoQuery.deLectura(
                List.of("id"), List.of(List.of(1)), 1);
        File directorio = directorioTemp.toFile();

        ErrorPersistencia ex = assertThrows(ErrorPersistencia.class,
                () -> exportador.exportar(resultado, directorio));
        assertNotNull(ex.getCause());
        assertInstanceOf(IOException.class, ex.getCause());
    }
}
