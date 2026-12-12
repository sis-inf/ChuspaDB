package edu.sisinf.chuspadb.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.dao.ConexionDAOSQLite;
import edu.sisinf.chuspadb.modelo.Conexion;
import edu.sisinf.chuspadb.modelo.ImportacionResultado;
import edu.sisinf.chuspadb.modelo.ResultadoQuery;
import edu.sisinf.chuspadb.modelo.TipoMotor;
import edu.sisinf.chuspadb.servicio.ExportadorCSV;
import edu.sisinf.chuspadb.servicio.ExportadorExcel;
import edu.sisinf.chuspadb.servicio.ExportadorJSON;
import edu.sisinf.chuspadb.servicio.ImportadorCSV;
import edu.sisinf.chuspadb.servicio.ImportadorJSON;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba de integración: exporta un {@link ResultadoQuery} con valores {@code NULL}, comas,
 * comillas, saltos de línea y tildes a CSV, JSON y XLSX en disco ({@code @TempDir}), verifica los
 * archivos generados y reimporta CSV y JSON en una base SQLite real.
 */
class ImportExportIntegracionTest {

  private static final List<String> COLUMNAS = List.of("id", "nombre", "nota", "comentario");
  private static final String TABLA = "resultado";

  @TempDir Path directorio;

  private final ConexionDAOSQLite dao = new ConexionDAOSQLite();
  private Conexion conexion;

  @BeforeEach
  void prepararBaseSqlite() throws SQLException {
    conexion =
        new Conexion("sqlite-test", "localhost", 0, directorio.resolve("destino.db").toString(), "", "");
    conexion.setTipoMotor(TipoMotor.SQLITE);
    try (Connection conn = dao.abrir(conexion);
        Statement stmt = conn.createStatement()) {
      stmt.execute(
          "CREATE TABLE "
              + TABLA
              + " (id INTEGER PRIMARY KEY, nombre TEXT, nota TEXT, comentario TEXT)");
    }
  }

  // ---------- CSV ----------

  @Test
  void csvExportaCasosBordeYSeReimportaEnSqlite() throws IOException, SQLException {
    File archivo = directorio.resolve("salida.csv").toFile();

    new ExportadorCSV().exportar(resultadoConCasosBorde(), archivo);

    String contenido = Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
    assertEquals(
        "id,nombre,nota,comentario\n"
            + "1,José Peña,9.5,\"Dijo \"\"hola\"\", y se fue\"\n"
            + "2,Ñandú,,áéíóú ü ñ ¿qué?\n"
            + "3,\"María, la grande\",7.0,\"línea1\nlínea2\"\n",
        contenido);

    ImportacionResultado importacion =
        new ImportadorCSV().importar(archivo.toPath(), TABLA, conexion, dao);

    assertEquals(3, importacion.filasInsertadas());
    assertEquals(0, importacion.filasFallidas());
    assertTrue(importacion.errores().isEmpty());

    List<List<String>> filas = leerTabla();
    assertEquals(3, filas.size());
    assertEquals(List.of("1", "José Peña", "9.5", "Dijo \"hola\", y se fue"), filas.get(0));
    assertEquals("2", filas.get(1).get(0));
    assertEquals("Ñandú", filas.get(1).get(1));
    // El CSV representa NULL como celda vacía; el importador la guarda como texto vacío.
    String notaNula = filas.get(1).get(2);
    assertTrue(notaNula == null || notaNula.isEmpty());
    assertEquals("áéíóú ü ñ ¿qué?", filas.get(1).get(3));
    assertEquals(List.of("3", "María, la grande", "7.0", "línea1\nlínea2"), filas.get(2));
  }

  @Test
  void csvConResultadoVacioGeneraSoloCabeceraYNoInsertaFilas() throws IOException, SQLException {
    File archivo = directorio.resolve("vacio.csv").toFile();

    new ExportadorCSV().exportar(resultadoVacio(), archivo);

    assertEquals(
        "id,nombre,nota,comentario\n", Files.readString(archivo.toPath(), StandardCharsets.UTF_8));
    ImportacionResultado importacion =
        new ImportadorCSV().importar(archivo.toPath(), TABLA, conexion, dao);
    assertEquals(0, importacion.filasInsertadas());
    assertEquals(0, importacion.filasFallidas());
    assertTrue(leerTabla().isEmpty());
  }

  // ---------- JSON ----------

  @Test
  void jsonExportaCasosBordeYSeReimportaEnSqlite() throws IOException, SQLException {
    File archivo = directorio.resolve("salida.json").toFile();

    new ExportadorJSON().exportar(resultadoConCasosBorde(), archivo);

    String texto = Files.readString(archivo.toPath(), StandardCharsets.UTF_8);
    assertTrue(texto.contains("José Peña"));
    assertTrue(texto.contains("Ñandú"));
    JsonNode raiz = new ObjectMapper().readTree(archivo);
    assertTrue(raiz.isArray());
    assertEquals(3, raiz.size());
    assertEquals(1, raiz.get(0).get("id").asInt());
    assertEquals("José Peña", raiz.get(0).get("nombre").textValue());
    assertEquals(9.5, raiz.get(0).get("nota").doubleValue());
    assertEquals("Dijo \"hola\", y se fue", raiz.get(0).get("comentario").textValue());
    assertTrue(raiz.get(1).get("nota").isNull());
    assertEquals("línea1\nlínea2", raiz.get(2).get("comentario").textValue());

    ImportacionResultado importacion =
        new ImportadorJSON().importar(archivo.toPath(), TABLA, conexion, dao);

    assertEquals(3, importacion.filasInsertadas());
    assertEquals(0, importacion.filasFallidas());
    List<List<String>> filas = leerTabla();
    assertEquals(List.of("1", "José Peña", "9.5", "Dijo \"hola\", y se fue"), filas.get(0));
    assertEquals("Ñandú", filas.get(1).get(1));
    assertNull(filas.get(1).get(2));
    assertEquals(List.of("3", "María, la grande", "7.0", "línea1\nlínea2"), filas.get(2));
  }

  @Test
  void jsonConResultadoVacioGeneraArrayVacioQueElImportadorRechaza() throws IOException {
    File archivo = directorio.resolve("vacio.json").toFile();

    new ExportadorJSON().exportar(resultadoVacio(), archivo);

    JsonNode raiz = new ObjectMapper().readTree(archivo);
    assertTrue(raiz.isArray());
    assertEquals(0, raiz.size());
    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorJSON().importar(archivo.toPath(), TABLA, conexion, dao));
  }

  // ---------- Excel ----------

  @Test
  void excelExportaCasosBordeEnUnXlsxLegible() throws IOException {
    File archivo = directorio.resolve("salida.xlsx").toFile();

    new ExportadorExcel().exportar(resultadoConCasosBorde(), archivo);

    assertTrue(archivo.length() > 0);
    try (FileInputStream entrada = new FileInputStream(archivo);
        XSSFWorkbook libro = new XSSFWorkbook(entrada)) {
      Sheet hoja = libro.getSheet("Resultado");
      assertEquals(3, hoja.getLastRowNum());
      Row cabecera = hoja.getRow(0);
      for (int c = 0; c < COLUMNAS.size(); c++) {
        assertEquals(COLUMNAS.get(c), cabecera.getCell(c).getStringCellValue());
      }

      Row primera = hoja.getRow(1);
      assertEquals(1.0, primera.getCell(0).getNumericCellValue());
      assertEquals("José Peña", primera.getCell(1).getStringCellValue());
      assertEquals(9.5, primera.getCell(2).getNumericCellValue());
      assertEquals("Dijo \"hola\", y se fue", primera.getCell(3).getStringCellValue());

      Row segunda = hoja.getRow(2);
      assertEquals("Ñandú", segunda.getCell(1).getStringCellValue());
      assertEquals(CellType.BLANK, segunda.getCell(2).getCellType());
      assertEquals("áéíóú ü ñ ¿qué?", segunda.getCell(3).getStringCellValue());

      Row tercera = hoja.getRow(3);
      assertEquals("María, la grande", tercera.getCell(1).getStringCellValue());
      assertEquals(7.0, tercera.getCell(2).getNumericCellValue());
      assertEquals("línea1\nlínea2", tercera.getCell(3).getStringCellValue());
    }
  }

  @Test
  void excelConResultadoVacioGeneraSoloLaCabecera() throws IOException {
    File archivo = directorio.resolve("vacio.xlsx").toFile();

    new ExportadorExcel().exportar(resultadoVacio(), archivo);

    try (FileInputStream entrada = new FileInputStream(archivo);
        XSSFWorkbook libro = new XSSFWorkbook(entrada)) {
      Sheet hoja = libro.getSheet("Resultado");
      assertEquals(0, hoja.getLastRowNum());
      assertEquals("id", hoja.getRow(0).getCell(0).getStringCellValue());
      assertEquals("comentario", hoja.getRow(0).getCell(3).getStringCellValue());
    }
  }

  // ---------- Casos negativos ----------

  @Test
  void importarCsvInexistenteLanzaErrorPersistencia() {
    Path inexistente = directorio.resolve("no-existe.csv");

    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorCSV().importar(inexistente, TABLA, conexion, dao));
    assertFalse(Files.exists(inexistente));
  }

  @Test
  void importarJsonInexistenteLanzaErrorPersistencia() {
    Path inexistente = directorio.resolve("no-existe.json");

    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorJSON().importar(inexistente, TABLA, conexion, dao));
  }

  @Test
  void importarCsvVacioOConCabeceraInvalidaLanzaErrorPersistenciaSinInsertar()
      throws IOException, SQLException {
    Path vacio = Files.writeString(directorio.resolve("vacio-total.csv"), "");
    Path cabeceraInvalida =
        Files.writeString(
            directorio.resolve("cabecera.csv"),
            "id,nombre completo\n1,Ana\n",
            StandardCharsets.UTF_8);

    assertThrows(
        ErrorPersistencia.class, () -> new ImportadorCSV().importar(vacio, TABLA, conexion, dao));
    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorCSV().importar(cabeceraInvalida, TABLA, conexion, dao));
    assertTrue(leerTabla().isEmpty());
  }

  @Test
  void importarCsvConFilasRepetidasCuentaLasFallidasSinAbortar() throws IOException, SQLException {
    Path csv =
        Files.writeString(
            directorio.resolve("repetidas.csv"), "id,nombre\n1,Ana\n1,Beto\n2,Carla\n");

    ImportacionResultado importacion = new ImportadorCSV().importar(csv, TABLA, conexion, dao);

    assertEquals(2, importacion.filasInsertadas());
    assertEquals(1, importacion.filasFallidas());
    assertEquals(1, importacion.errores().size());
    assertEquals(2, leerTabla().size());
  }

  @Test
  void importarJsonMalformadoLanzaErrorPersistenciaSinInsertar() throws IOException, SQLException {
    Path truncado = Files.writeString(directorio.resolve("truncado.json"), "[{\"id\": 1, ");
    Path raizInvalida = Files.writeString(directorio.resolve("raiz.json"), "{\"id\": 1}");

    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorJSON().importar(truncado, TABLA, conexion, dao));
    assertThrows(
        ErrorPersistencia.class,
        () -> new ImportadorJSON().importar(raizInvalida, TABLA, conexion, dao));
    assertTrue(leerTabla().isEmpty());
  }

  @Test
  void exportarUnResultadoQueNoEsDeLecturaLanzaErrorPersistencia() {
    ResultadoQuery escritura = ResultadoQuery.deEscritura(1, 0);
    File csv = directorio.resolve("e.csv").toFile();
    File json = directorio.resolve("e.json").toFile();
    File xlsx = directorio.resolve("e.xlsx").toFile();

    assertThrows(ErrorPersistencia.class, () -> new ExportadorCSV().exportar(escritura, csv));
    assertThrows(ErrorPersistencia.class, () -> new ExportadorJSON().exportar(escritura, json));
    assertThrows(ErrorPersistencia.class, () -> new ExportadorExcel().exportar(escritura, xlsx));
    assertFalse(xlsx.exists());
  }

  // ---------- Utilidades ----------

  private static ResultadoQuery resultadoConCasosBorde() {
    List<List<Object>> filas = new ArrayList<>();
    filas.add(Arrays.<Object>asList(1, "José Peña", 9.5, "Dijo \"hola\", y se fue"));
    filas.add(Arrays.<Object>asList(2, "Ñandú", null, "áéíóú ü ñ ¿qué?"));
    filas.add(Arrays.<Object>asList(3, "María, la grande", 7.0, "línea1\nlínea2"));
    return ResultadoQuery.deLectura(COLUMNAS, filas, 0);
  }

  private static ResultadoQuery resultadoVacio() {
    return ResultadoQuery.deLectura(COLUMNAS, List.of(), 0);
  }

  private List<List<String>> leerTabla() throws SQLException {
    List<List<String>> filas = new ArrayList<>();
    try (Connection conn = dao.abrir(conexion);
        Statement stmt = conn.createStatement();
        ResultSet rs =
            stmt.executeQuery("SELECT id, nombre, nota, comentario FROM " + TABLA + " ORDER BY id")) {
      while (rs.next()) {
        List<String> fila = new ArrayList<>();
        for (int c = 1; c <= COLUMNAS.size(); c++) {
          fila.add(rs.getString(c));
        }
        filas.add(fila);
      }
    }
    return filas;
  }
}