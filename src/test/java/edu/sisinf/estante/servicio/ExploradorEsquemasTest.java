package edu.sisinf.chuspadb.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import edu.sisinf.chuspadb.core.ErrorQuery;
import edu.sisinf.chuspadb.modelo.ColumnaInfo;
import edu.sisinf.chuspadb.modelo.Esquema;
import edu.sisinf.chuspadb.modelo.Tabla;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.stubbing.OngoingStubbing;

/**
 * Pruebas unitarias de {@link ExploradorEsquemas}: extraccion de metadatos de
 * esquemas, tablas, columnas y claves foraneas usando mocks de JDBC.
 */
@DisplayName("ExploradorEsquemas")
class ExploradorEsquemasTest {

    private static final String URL_SQLITE = "jdbc:sqlite:prueba.db";
    private static final String URL_MYSQL = "jdbc:mysql://localhost:3306/";

    private Connection conexion;
    private DatabaseMetaData metaData;
    private ExploradorEsquemas explorador;

    @BeforeEach
    void preparar() throws SQLException {
        conexion = mock(Connection.class);
        metaData = mock(DatabaseMetaData.class);
        when(conexion.isClosed()).thenReturn(false);
        when(conexion.getMetaData()).thenReturn(metaData);
        explorador = new ExploradorEsquemas();
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    /** Crea un ResultSet mock que devuelve exactamente {@code filas} filas. */
    private static ResultSet resultSetConFilas(int filas) throws SQLException {
        ResultSet rs = mock(ResultSet.class);
        OngoingStubbing<Boolean> secuencia = when(rs.next());
        for (int i = 0; i < filas; i++) {
            secuencia = secuencia.thenReturn(true);
        }
        secuencia.thenReturn(false);
        return rs;
    }

    /** Define los valores consecutivos (uno por fila) de una columna de texto. */
    private static void columna(ResultSet rs, String nombre, String... valores) throws SQLException {
        when(rs.getString(nombre)).thenReturn(valores[0], Arrays.copyOfRange(valores, 1, valores.length));
    }

    /** Verifica que se lance ErrorQuery con el mensaje esperado y la devuelve. */
    private static ErrorQuery esperarErrorQuery(Executable accion, String fragmentoMensaje) {
        ErrorQuery error = assertThrows(ErrorQuery.class, accion);
        assertNotNull(error.getMessage());
        assertTrue(error.getMessage().contains(fragmentoMensaje),
                "Mensaje inesperado: " + error.getMessage());
        return error;
    }

    private static List<String> nombresEsquemas(List<Esquema> esquemas) {
        return esquemas.stream().map(Esquema::getNombre).toList();
    }

    private static List<String> nombresTablas(List<Tabla> tablas) {
        return tablas.stream().map(Tabla::getNombre).toList();
    }

    // ------------------------------------------------------------------
    // listarEsquemas
    // ------------------------------------------------------------------

    @Nested
    @DisplayName("listarEsquemas")
    class ListarEsquemas {

        @Test
        @DisplayName("rechaza una conexion nula")
        void rechazaConexionNula() {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> explorador.listarEsquemas(null));
            assertTrue(error.getMessage().contains("nula"));
        }

        @Test
        @DisplayName("SQLite devuelve unicamente el esquema main sin consultar catalogos")
        void sqliteDevuelveMain() throws SQLException {
            when(metaData.getURL()).thenReturn(URL_SQLITE);

            List<Esquema> esquemas = explorador.listarEsquemas(conexion);

            assertEquals(1, esquemas.size());
            assertEquals("main", esquemas.get(0).getNombre());
            assertNotNull(esquemas.get(0).getTablas());
            assertTrue(esquemas.get(0).getTablas().isEmpty());
            verify(metaData, never()).getCatalogs();
        }

        @Test
        @DisplayName("MySQL lista los catalogos como esquemas y cierra el ResultSet")
        void mysqlListaCatalogos() throws SQLException {
            ResultSet catalogos = resultSetConFilas(3);
            columna(catalogos, "TABLE_CAT", "tienda", "inventario", "ventas");
            when(metaData.getURL()).thenReturn(URL_MYSQL);
            when(metaData.getCatalogs()).thenReturn(catalogos);

            List<Esquema> esquemas = explorador.listarEsquemas(conexion);

            assertEquals(List.of("tienda", "inventario", "ventas"), nombresEsquemas(esquemas));
            verify(catalogos).close();
        }

        @Test
        @DisplayName("usa los catalogos cuando la URL del driver es nula")
        void urlNulaUsaCatalogos() throws SQLException {
            ResultSet catalogos = resultSetConFilas(1);
            columna(catalogos, "TABLE_CAT", "central");
            when(metaData.getURL()).thenReturn(null);
            when(metaData.getCatalogs()).thenReturn(catalogos);

            List<Esquema> esquemas = explorador.listarEsquemas(conexion);

            assertEquals(List.of("central"), nombresEsquemas(esquemas));
        }

        @Test
        @DisplayName("omite catalogos con nombre nulo")
        void omiteCatalogosNulos() throws SQLException {
            ResultSet catalogos = resultSetConFilas(3);
            columna(catalogos, "TABLE_CAT", "uno", null, "tres");
            when(metaData.getURL()).thenReturn(URL_MYSQL);
            when(metaData.getCatalogs()).thenReturn(catalogos);

            List<Esquema> esquemas = explorador.listarEsquemas(conexion);

            assertEquals(List.of("uno", "tres"), nombresEsquemas(esquemas));
        }

        @Test
        @DisplayName("devuelve lista vacia si no hay catalogos")
        void sinCatalogosDevuelveVacia() throws SQLException {
            when(metaData.getURL()).thenReturn(URL_MYSQL);
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getCatalogs()).thenReturn(vacio);

            List<Esquema> esquemas = explorador.listarEsquemas(conexion);

            assertNotNull(esquemas);
            assertTrue(esquemas.isEmpty());
        }

        @Test
        @DisplayName("cada llamada devuelve una lista nueva e independiente")
        void listasIndependientes() throws SQLException {
            when(metaData.getURL()).thenReturn(URL_SQLITE);

            List<Esquema> primera = explorador.listarEsquemas(conexion);
            List<Esquema> segunda = explorador.listarEsquemas(conexion);

            assertNotSame(primera, segunda);
            assertEquals(primera, segunda);
        }

        @Test
        @DisplayName("lanza ErrorQuery si la conexion esta cerrada")
        void conexionCerrada() throws SQLException {
            when(conexion.isClosed()).thenReturn(true);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarEsquemas(conexion),
                    "No se pudieron listar los esquemas");

            assertInstanceOf(SQLException.class, error.getCause());
            assertTrue(error.getCause().getMessage().contains("cerrada"));
            verify(conexion, never()).getMetaData();
        }

        @Test
        @DisplayName("lanza ErrorQuery si los metadatos son nulos")
        void metadatosNulos() throws SQLException {
            when(conexion.getMetaData()).thenReturn(null);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarEsquemas(conexion),
                    "No se pudieron listar los esquemas");

            assertInstanceOf(SQLException.class, error.getCause());
            assertTrue(error.getCause().getMessage().contains("metadatos"));
        }

        @Test
        @DisplayName("envuelve la SQLException de isClosed en ErrorQuery")
        void errorEnIsClosed() throws SQLException {
            SQLException causa = new SQLException("fallo en isClosed");
            when(conexion.isClosed()).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarEsquemas(conexion),
                    "No se pudieron listar los esquemas");

            assertSame(causa, error.getCause());
        }

        @Test
        @DisplayName("envuelve la SQLException de getCatalogs en ErrorQuery")
        void errorEnGetCatalogs() throws SQLException {
            SQLException causa = new SQLException("sin permisos", "42000", 1044);
            when(metaData.getURL()).thenReturn(URL_MYSQL);
            when(metaData.getCatalogs()).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarEsquemas(conexion),
                    "No se pudieron listar los esquemas");

            assertSame(causa, error.getCause());
            assertTrue(error.obtenerDetalleCompleto().contains("SQLState=42000"));
        }

        @Test
        @DisplayName("envuelve la SQLException de getURL en ErrorQuery")
        void errorEnGetUrl() throws SQLException {
            SQLException causa = new SQLException("fallo en getURL");
            when(metaData.getURL()).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarEsquemas(conexion),
                    "No se pudieron listar los esquemas");

            assertSame(causa, error.getCause());
        }
    }

    // ------------------------------------------------------------------
    // listarTablas
    // ------------------------------------------------------------------

    @Nested
    @DisplayName("listarTablas")
    class ListarTablas {

        @Test
        @DisplayName("rechaza una conexion nula")
        void rechazaConexionNula() {
            assertThrows(IllegalArgumentException.class, () -> explorador.listarTablas(null, "tienda"));
        }

        @ParameterizedTest(name = "rechaza el esquema [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t"})
        void rechazaEsquemaInvalido(String esquema) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> explorador.listarTablas(conexion, esquema));

            assertTrue(error.getMessage().contains("esquema"));
            verifyNoInteractions(metaData);
        }

        @Test
        @DisplayName("devuelve las tablas del esquema con su nombre de esquema")
        void devuelveTablas() throws SQLException {
            ResultSet rs = resultSetConFilas(3);
            columna(rs, "TABLE_NAME", "clientes", "pedidos", "productos");
            when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

            List<Tabla> tablas = explorador.listarTablas(conexion, "tienda");

            assertEquals(List.of("clientes", "pedidos", "productos"), nombresTablas(tablas));
            for (Tabla tabla : tablas) {
                assertEquals("tienda", tabla.getEsquema());
                assertNotNull(tabla.getColumnas());
                assertTrue(tabla.getColumnas().isEmpty());
            }
            verify(rs).close();
        }

        @Test
        @DisplayName("consulta getTables solo por tipo TABLE y con patron %")
        void consultaSoloTipoTable() throws SQLException {
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getTables(any(), any(), any(), any())).thenReturn(vacio);

            explorador.listarTablas(conexion, "tienda");

            ArgumentCaptor<String[]> tipos = ArgumentCaptor.forClass(String[].class);
            verify(metaData).getTables(eq("tienda"), isNull(), eq("%"), tipos.capture());
            assertEquals(1, tipos.getValue().length);
            assertEquals("TABLE", tipos.getValue()[0]);
        }

        @Test
        @DisplayName("omite filas con nombre de tabla nulo")
        void omiteTablasNulas() throws SQLException {
            ResultSet rs = resultSetConFilas(3);
            columna(rs, "TABLE_NAME", "a", null, "c");
            when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

            List<Tabla> tablas = explorador.listarTablas(conexion, "tienda");

            assertEquals(List.of("a", "c"), nombresTablas(tablas));
        }

        @Test
        @DisplayName("devuelve lista vacia si el esquema no tiene tablas")
        void esquemaSinTablas() throws SQLException {
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getTables(any(), any(), any(), any())).thenReturn(vacio);

            List<Tabla> tablas = explorador.listarTablas(conexion, "vacio");

            assertNotNull(tablas);
            assertTrue(tablas.isEmpty());
        }

        @Test
        @DisplayName("lanza ErrorQuery si la conexion esta cerrada")
        void conexionCerrada() throws SQLException {
            when(conexion.isClosed()).thenReturn(true);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarTablas(conexion, "tienda"),
                    "tienda");

            assertInstanceOf(SQLException.class, error.getCause());
            verify(metaData, never()).getTables(any(), any(), any(), any());
        }

        @Test
        @DisplayName("lanza ErrorQuery si los metadatos son nulos")
        void metadatosNulos() throws SQLException {
            when(conexion.getMetaData()).thenReturn(null);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarTablas(conexion, "tienda"),
                    "No se pudieron listar las tablas del esquema tienda");

            assertTrue(error.getCause().getMessage().contains("metadatos"));
        }

        @Test
        @DisplayName("envuelve la SQLException de getTables y menciona el esquema")
        void errorEnGetTables() throws SQLException {
            SQLException causa = new SQLException("esquema inexistente");
            when(metaData.getTables(any(), any(), any(), any())).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarTablas(conexion, "fantasma"),
                    "fantasma");

            assertSame(causa, error.getCause());
        }

        @Test
        @DisplayName("envuelve la SQLException ocurrida al leer una fila")
        void errorAlLeerFila() throws SQLException {
            ResultSet rs = mock(ResultSet.class);
            SQLException causa = new SQLException("cursor roto");
            when(rs.next()).thenThrow(causa);
            when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

            ErrorQuery error = esperarErrorQuery(() -> explorador.listarTablas(conexion, "tienda"),
                    "No se pudieron listar las tablas");

            assertSame(causa, error.getCause());
            verify(rs).close();
        }
    }

    // ------------------------------------------------------------------
    // getColumnas
    // ------------------------------------------------------------------

    @Nested
    @DisplayName("getColumnas")
    class GetColumnas {

        /** Prepara un ResultSet de claves primarias con los nombres dados. */
        private ResultSet claves(String... nombres) throws SQLException {
            ResultSet rsPk = resultSetConFilas(nombres.length);
            if (nombres.length > 0) {
                columna(rsPk, "COLUMN_NAME", nombres);
            }
            when(metaData.getPrimaryKeys(any(), any(), any())).thenReturn(rsPk);
            return rsPk;
        }

        @Test
        @DisplayName("rechaza una conexion nula")
        void rechazaConexionNula() {
            assertThrows(IllegalArgumentException.class,
                    () -> explorador.getColumnas(null, "tienda", "clientes"));
        }

        @ParameterizedTest(name = "rechaza el esquema [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t"})
        void rechazaEsquemaInvalido(String esquema) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> explorador.getColumnas(conexion, esquema, "clientes"));

            assertTrue(error.getMessage().contains("esquema"));
            verifyNoInteractions(metaData);
        }

        @ParameterizedTest(name = "rechaza la tabla [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t"})
        void rechazaTablaInvalida(String tabla) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> explorador.getColumnas(conexion, "tienda", tabla));

            assertTrue(error.getMessage().contains("tabla"));
            verifyNoInteractions(metaData);
        }

        @Test
        @DisplayName("combina los metadatos de columnas con las claves primarias")
        void combinaColumnasYClaves() throws SQLException {
            claves("id");
            ResultSet rs = resultSetConFilas(3);
            columna(rs, "COLUMN_NAME", "id", "nombre", "precio");
            columna(rs, "TYPE_NAME", "INT", "VARCHAR", "DECIMAL");
            columna(rs, "IS_NULLABLE", "NO", "YES", "YES");
            columna(rs, "COLUMN_DEF", null, "N/A", null);
            when(rs.getInt("COLUMN_SIZE")).thenReturn(11, 100, 0);
            when(rs.wasNull()).thenReturn(false, false, true);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            List<ColumnaInfo> columnas = explorador.getColumnas(conexion, "tienda", "productos");

            assertEquals(3, columnas.size());
            assertEquals(new ColumnaInfo("id", "INT", false, 11, null, true), columnas.get(0));
            assertEquals(new ColumnaInfo("nombre", "VARCHAR", true, 100, "N/A", false), columnas.get(1));
            assertEquals(new ColumnaInfo("precio", "DECIMAL", true, null, null, false), columnas.get(2));
        }

        @Test
        @DisplayName("consulta claves y columnas con esquema, tabla y patron %")
        void consultaConParametrosEsperados() throws SQLException {
            claves();
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(vacio);

            explorador.getColumnas(conexion, "tienda", "productos");

            verify(metaData).getPrimaryKeys("tienda", null, "productos");
            verify(metaData).getColumns("tienda", null, "productos", "%");
        }

        @Test
        @DisplayName("marca todas las columnas de una clave primaria compuesta")
        void clavePrimariaCompuesta() throws SQLException {
            claves("pedido_id", "producto_id");
            ResultSet rs = resultSetConFilas(3);
            columna(rs, "COLUMN_NAME", "pedido_id", "producto_id", "cantidad");
            columna(rs, "TYPE_NAME", "INT", "INT", "INT");
            columna(rs, "IS_NULLABLE", "NO", "NO", "YES");
            columna(rs, "COLUMN_DEF", null, null, "1");
            when(rs.getInt("COLUMN_SIZE")).thenReturn(11, 11, 11);
            when(rs.wasNull()).thenReturn(false);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            List<ColumnaInfo> columnas = explorador.getColumnas(conexion, "tienda", "detalle");

            assertTrue(columnas.get(0).esPrimaryKey());
            assertTrue(columnas.get(1).esPrimaryKey());
            assertEquals(false, columnas.get(2).esPrimaryKey());
            assertEquals("1", columnas.get(2).valorDefault());
        }

        @Test
        @DisplayName("ninguna columna es clave primaria si la tabla no la define")
        void sinClavePrimaria() throws SQLException {
            claves();
            ResultSet rs = resultSetConFilas(2);
            columna(rs, "COLUMN_NAME", "a", "b");
            columna(rs, "TYPE_NAME", "TEXT", "TEXT");
            columna(rs, "IS_NULLABLE", "YES", "YES");
            columna(rs, "COLUMN_DEF", null, null);
            when(rs.getInt("COLUMN_SIZE")).thenReturn(0);
            when(rs.wasNull()).thenReturn(true);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            List<ColumnaInfo> columnas = explorador.getColumnas(conexion, "main", "notas");

            assertEquals(2, columnas.size());
            assertTrue(columnas.stream().noneMatch(ColumnaInfo::esPrimaryKey));
            assertTrue(columnas.stream().allMatch(c -> c.tamano() == null));
        }

        @Test
        @DisplayName("solo el valor exacto YES hace nullable a la columna")
        void nullableSoloConYesExacto() throws SQLException {
            claves();
            ResultSet rs = resultSetConFilas(4);
            columna(rs, "COLUMN_NAME", "c1", "c2", "c3", "c4");
            columna(rs, "TYPE_NAME", "INT", "INT", "INT", "INT");
            columna(rs, "IS_NULLABLE", "YES", "yes", "", null);
            columna(rs, "COLUMN_DEF", null, null, null, null);
            when(rs.getInt("COLUMN_SIZE")).thenReturn(10);
            when(rs.wasNull()).thenReturn(false);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            List<ColumnaInfo> columnas = explorador.getColumnas(conexion, "tienda", "t");

            assertTrue(columnas.get(0).nullable());
            assertEquals(false, columnas.get(1).nullable());
            assertEquals(false, columnas.get(2).nullable());
            assertEquals(false, columnas.get(3).nullable());
        }

        @Test
        @DisplayName("devuelve lista vacia si la tabla no tiene columnas")
        void tablaSinColumnas() throws SQLException {
            claves();
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(vacio);

            List<ColumnaInfo> columnas = explorador.getColumnas(conexion, "tienda", "vacia");

            assertNotNull(columnas);
            assertTrue(columnas.isEmpty());
        }

        @Test
        @DisplayName("propaga NullPointerException si una columna llega sin nombre")
        void columnaSinNombrePropagaNpe() throws SQLException {
            claves();
            ResultSet rs = resultSetConFilas(1);
            columna(rs, "COLUMN_NAME", (String) null);
            columna(rs, "TYPE_NAME", "INT");
            columna(rs, "IS_NULLABLE", "YES");
            columna(rs, "COLUMN_DEF", (String) null);
            when(rs.getInt("COLUMN_SIZE")).thenReturn(1);
            when(rs.wasNull()).thenReturn(false);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            assertThrows(NullPointerException.class,
                    () -> explorador.getColumnas(conexion, "tienda", "rara"));
        }

        @Test
        @DisplayName("lanza ErrorQuery si la conexion esta cerrada")
        void conexionCerrada() throws SQLException {
            when(conexion.isClosed()).thenReturn(true);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getColumnas(conexion, "tienda", "clientes"), "clientes");

            assertInstanceOf(SQLException.class, error.getCause());
            verify(conexion, never()).getMetaData();
        }

        @Test
        @DisplayName("lanza ErrorQuery si los metadatos son nulos")
        void metadatosNulos() throws SQLException {
            when(conexion.getMetaData()).thenReturn(null);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getColumnas(conexion, "tienda", "clientes"),
                    "No se pudieron obtener las columnas de la tabla clientes");

            assertTrue(error.getCause().getMessage().contains("metadatos"));
        }

        @Test
        @DisplayName("si falla getPrimaryKeys envuelve el error y no consulta las columnas")
        void errorEnGetPrimaryKeys() throws SQLException {
            SQLException causa = new SQLException("fallo en claves");
            when(metaData.getPrimaryKeys(any(), any(), any())).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getColumnas(conexion, "tienda", "clientes"), "clientes");

            assertSame(causa, error.getCause());
            verify(metaData, never()).getColumns(any(), any(), any(), any());
        }

        @Test
        @DisplayName("si falla getColumns envuelve el error y cierra el ResultSet de claves")
        void errorEnGetColumns() throws SQLException {
            ResultSet rsPk = claves("id");
            SQLException causa = new SQLException("tabla inexistente");
            when(metaData.getColumns(any(), any(), any(), any())).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getColumnas(conexion, "tienda", "fantasma"), "fantasma");

            assertSame(causa, error.getCause());
            verify(rsPk).close();
        }

        @Test
        @DisplayName("envuelve la SQLException ocurrida al leer una fila de columnas")
        void errorAlLeerFila() throws SQLException {
            claves();
            ResultSet rs = mock(ResultSet.class);
            SQLException causa = new SQLException("cursor roto");
            when(rs.next()).thenReturn(true);
            when(rs.getString("COLUMN_NAME")).thenThrow(causa);
            when(metaData.getColumns(any(), any(), any(), any())).thenReturn(rs);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getColumnas(conexion, "tienda", "clientes"),
                    "No se pudieron obtener las columnas");

            assertSame(causa, error.getCause());
            verify(rs).close();
        }
    }

    // ------------------------------------------------------------------
    // getClavesForaneas
    // ------------------------------------------------------------------

    @Nested
    @DisplayName("getClavesForaneas")
    class GetClavesForaneas {

        @Test
        @DisplayName("rechaza una conexion nula")
        void rechazaConexionNula() {
            assertThrows(IllegalArgumentException.class,
                    () -> explorador.getClavesForaneas(null, "tienda", "pedidos"));
        }

        @ParameterizedTest(name = "rechaza el esquema [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t"})
        void rechazaEsquemaInvalido(String esquema) {
            assertThrows(IllegalArgumentException.class,
                    () -> explorador.getClavesForaneas(conexion, esquema, "pedidos"));
            verifyNoInteractions(metaData);
        }

        @ParameterizedTest(name = "rechaza la tabla [{0}]")
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t"})
        void rechazaTablaInvalida(String tabla) {
            assertThrows(IllegalArgumentException.class,
                    () -> explorador.getClavesForaneas(conexion, "tienda", tabla));
            verifyNoInteractions(metaData);
        }

        @Test
        @DisplayName("devuelve columna FK -> tabla referenciada conservando el orden")
        void devuelveClavesEnOrden() throws SQLException {
            ResultSet rs = resultSetConFilas(2);
            columna(rs, "FKCOLUMN_NAME", "cliente_id", "producto_id");
            columna(rs, "PKTABLE_NAME", "clientes", "productos");
            when(metaData.getImportedKeys(any(), any(), any())).thenReturn(rs);

            Map<String, String> claves = explorador.getClavesForaneas(conexion, "tienda", "pedidos");

            assertEquals(2, claves.size());
            assertEquals("clientes", claves.get("cliente_id"));
            assertEquals("productos", claves.get("producto_id"));
            assertEquals(List.of("cliente_id", "producto_id"), new ArrayList<>(claves.keySet()));
            verify(metaData).getImportedKeys("tienda", null, "pedidos");
            verify(rs).close();
        }

        @Test
        @DisplayName("devuelve un mapa vacio si la tabla no tiene claves foraneas")
        void sinClavesForaneas() throws SQLException {
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getImportedKeys(any(), any(), any())).thenReturn(vacio);

            Map<String, String> claves = explorador.getClavesForaneas(conexion, "tienda", "clientes");

            assertNotNull(claves);
            assertTrue(claves.isEmpty());
        }

        @Test
        @DisplayName("omite filas con columna o tabla referenciada nula")
        void omiteFilasIncompletas() throws SQLException {
            ResultSet rs = resultSetConFilas(4);
            columna(rs, "FKCOLUMN_NAME", "a_id", null, "c_id", "d_id");
            columna(rs, "PKTABLE_NAME", "a", "b", null, "d");
            when(metaData.getImportedKeys(any(), any(), any())).thenReturn(rs);

            Map<String, String> claves = explorador.getClavesForaneas(conexion, "tienda", "t");

            assertEquals(Map.of("a_id", "a", "d_id", "d"), claves);
        }

        @Test
        @DisplayName("una columna FK repetida conserva la ultima tabla referenciada")
        void columnaRepetidaConservaUltima() throws SQLException {
            ResultSet rs = resultSetConFilas(2);
            columna(rs, "FKCOLUMN_NAME", "ref_id", "ref_id");
            columna(rs, "PKTABLE_NAME", "primera", "segunda");
            when(metaData.getImportedKeys(any(), any(), any())).thenReturn(rs);

            Map<String, String> claves = explorador.getClavesForaneas(conexion, "tienda", "t");

            assertEquals(1, claves.size());
            assertEquals("segunda", claves.get("ref_id"));
        }

        @Test
        @DisplayName("lanza ErrorQuery si la conexion esta cerrada")
        void conexionCerrada() throws SQLException {
            when(conexion.isClosed()).thenReturn(true);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getClavesForaneas(conexion, "tienda", "pedidos"), "pedidos");

            assertInstanceOf(SQLException.class, error.getCause());
            verify(metaData, never()).getImportedKeys(any(), any(), any());
        }

        @Test
        @DisplayName("lanza ErrorQuery si los metadatos son nulos")
        void metadatosNulos() throws SQLException {
            when(conexion.getMetaData()).thenReturn(null);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getClavesForaneas(conexion, "tienda", "pedidos"),
                    "No se pudieron obtener las claves foráneas de la tabla pedidos");

            assertTrue(error.getCause().getMessage().contains("metadatos"));
        }

        @Test
        @DisplayName("envuelve la SQLException de getImportedKeys en ErrorQuery")
        void errorEnGetImportedKeys() throws SQLException {
            SQLException causa = new SQLException("fallo en FK");
            when(metaData.getImportedKeys(any(), any(), any())).thenThrow(causa);

            ErrorQuery error = esperarErrorQuery(
                    () -> explorador.getClavesForaneas(conexion, "tienda", "pedidos"), "pedidos");

            assertSame(causa, error.getCause());
        }

        @Test
        @DisplayName("consulta los metadatos una sola vez por llamada")
        void consultaUnaVez() throws SQLException {
            ResultSet vacio = resultSetConFilas(0);
            when(metaData.getImportedKeys(any(), any(), any())).thenReturn(vacio);

            explorador.getClavesForaneas(conexion, "tienda", "pedidos");

            verify(metaData, times(1)).getImportedKeys("tienda", null, "pedidos");
            verify(conexion, times(1)).getMetaData();
        }
    }

    @Test
    void postgresqlListaEsquemasReales() throws SQLException {
        when(metaData.getURL()).thenReturn(
                "jdbc:postgresql://localhost:5432/prueba");
        ResultSet rs = resultSetConFilas(1);
        columna(rs, "TABLE_SCHEM", "public");
        when(metaData.getSchemas()).thenReturn(rs);

        assertEquals(List.of("public"),
                nombresEsquemas(explorador.listarEsquemas(conexion)));
    }

    @Test
    void postgresqlListaTablasPorEsquema() throws SQLException {
        when(metaData.getURL()).thenReturn(
                "jdbc:postgresql://localhost:5432/prueba");
        ResultSet rs = resultSetConFilas(2);
        columna(rs, "TABLE_NAME", "chk_clientes", "chk_sin_pk");
        when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

        assertEquals(List.of("chk_clientes", "chk_sin_pk"),
                nombresTablas(explorador.listarTablas(conexion, "public")));

        verify(metaData).getTables(isNull(), eq("public"), eq("%"), any());
    }

    @Test
    void sqliteListaTablasSinCatalogo() throws SQLException {
        when(metaData.getURL()).thenReturn(URL_SQLITE);
        ResultSet rs = resultSetConFilas(2);
        columna(rs, "TABLE_NAME", "chk_clientes", "chk_sin_pk");
        when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

        assertEquals(List.of("chk_clientes", "chk_sin_pk"),
                nombresTablas(explorador.listarTablas(conexion, "main")));

        verify(metaData).getTables(isNull(), isNull(), eq("%"), any());
    }

    @Test
    void mysqlListaTablasPorCatalogo() throws SQLException {
        when(metaData.getURL()).thenReturn(URL_MYSQL);
        ResultSet rs = resultSetConFilas(2);
        columna(rs, "TABLE_NAME", "chk_clientes", "chk_sin_pk");
        when(metaData.getTables(any(), any(), any(), any())).thenReturn(rs);

        assertEquals(List.of("chk_clientes", "chk_sin_pk"),
                nombresTablas(explorador.listarTablas(conexion, "prueba")));

        verify(metaData).getTables(eq("prueba"), isNull(), eq("%"), any());
    }

}
