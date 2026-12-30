package edu.sisinf.chuspadb.servicio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.function.Executable;

import edu.sisinf.chuspadb.modelo.ColumnaInfo;
import edu.sisinf.chuspadb.modelo.Tabla;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneradorSQLTest {

    // ==================== helpers ====================

    private static ColumnaInfo columna(String nombre, boolean esPrimaryKey) {
        return new ColumnaInfo(nombre, "VARCHAR", true, null, null, esPrimaryKey);
    }

    private static Tabla tabla(String nombre, ColumnaInfo... columnas) {
        return new Tabla(nombre, "public", Arrays.asList(columnas));
    }

    private static void assertLanzaIae(Executable accion, String fragmentoMensaje) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, accion);
        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains(fragmentoMensaje),
                "El mensaje debia contener '" + fragmentoMensaje + "' pero fue: " + ex.getMessage());
    }

    // ==================== generarSelect ====================

    @Test
    @DisplayName("generarSelect con columnas [id, nombre] genera 'SELECT id, nombre FROM tabla'")
    void generarSelect_conColumnasIdYNombre_generaSelectCorrecto() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Arrays.asList("id", "nombre");
        String tabla = "tabla";

        // Act
        String resultado = generador.generarSelect(tabla, columnas);

        // Assert
        assertEquals("SELECT id, nombre FROM tabla", resultado);
    }

    @Test
    @DisplayName("generarSelect con una sola columna genera SELECT sin coma")
    void generarSelect_conUnaSolaColumna_generaSelectSinComa() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Collections.singletonList("id");
        String tabla = "tabla";

        // Act
        String resultado = generador.generarSelect(tabla, columnas);

        // Assert
        assertEquals("SELECT id FROM tabla", resultado);
    }

    @Test
    @DisplayName("generarSelect con lista de columnas vacia lanza IllegalArgumentException")
    void generarSelect_conColumnasVacias_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnasVacias = Collections.emptyList();

        assertLanzaIae(() -> generador.generarSelect("tabla", columnasVacias), "columnas");
    }

    @Test
    @DisplayName("generarSelect con lista de columnas nula lanza IllegalArgumentException")
    void generarSelect_conColumnasNulas_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarSelect("tabla", null), "columnas");
    }

    @Test
    @DisplayName("generarSelect con tabla nula lanza IllegalArgumentException")
    void generarSelect_conTablaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarSelect(null, Arrays.asList("id")), "tabla");
    }

    @Test
    @DisplayName("generarSelect con tabla en blanco lanza IllegalArgumentException")
    void generarSelect_conTablaEnBlanco_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarSelect("   ", Arrays.asList("id")), "tabla");
    }

    @Test
    @DisplayName("generarSelect con una columna en blanco lanza IllegalArgumentException")
    void generarSelect_conColumnaEnBlanco_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarSelect("tabla", Arrays.asList("id", " ")), "columna");
    }

    @Test
    @DisplayName("generarSelect con una columna nula lanza IllegalArgumentException")
    void generarSelect_conColumnaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarSelect("tabla", Arrays.asList("id", null)), "columna");
    }

    // ==================== generarInsert ====================

    @Test
    @DisplayName("generarInsert genera INSERT con placeholders ?")
    void generarInsert_generaInsertConPlaceholders() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Arrays.asList("id", "nombre", "email");
        String tabla = "usuarios";

        // Act
        String resultado = generador.generarInsert(tabla, columnas);

        // Assert
        assertEquals("INSERT INTO usuarios (id, nombre, email) VALUES (?, ?, ?)", resultado);
    }

    @Test
    @DisplayName("generarInsert con una sola columna genera un solo placeholder")
    void generarInsert_conUnaSolaColumna_generaUnSoloPlaceholder() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Collections.singletonList("id");
        String tabla = "usuarios";

        // Act
        String resultado = generador.generarInsert(tabla, columnas);

        // Assert
        assertEquals("INSERT INTO usuarios (id) VALUES (?)", resultado);
    }

    @Test
    @DisplayName("generarInsert con lista de columnas vacia lanza IllegalArgumentException")
    void generarInsert_conColumnasVacias_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnasVacias = Collections.emptyList();

        assertLanzaIae(() -> generador.generarInsert("usuarios", columnasVacias), "columnas");
    }

    @Test
    @DisplayName("generarInsert con tabla nula lanza IllegalArgumentException")
    void generarInsert_conTablaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarInsert(null, Arrays.asList("id")), "tabla");
    }

    // ==================== generarDelete ====================

    @Test
    @DisplayName("generarDelete genera DELETE con WHERE colPK = ?")
    void generarDelete_generaDeleteConWherePk() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        String tabla = "usuarios";
        String colPK = "id";

        // Act
        String resultado = generador.generarDelete(tabla, colPK);

        // Assert
        assertEquals("DELETE FROM usuarios WHERE id = ?", resultado);
    }

    @Test
    @DisplayName("generarDelete con tabla nula lanza IllegalArgumentException")
    void generarDelete_conTablaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarDelete(null, "id"), "tabla");
    }

    @Test
    @DisplayName("generarDelete con clave primaria en blanco lanza IllegalArgumentException")
    void generarDelete_conClavePrimariaEnBlanco_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarDelete("usuarios", ""), "clave primaria");
    }

    // ==================== generarUpdate ====================

    @Test
    @DisplayName("generarUpdate genera UPDATE con SET y WHERE")
    void generarUpdate_generaUpdateConSetYWhere() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Arrays.asList("id", "nombre", "email");
        String tabla = "usuarios";
        String colPK = "id";

        // Act
        String resultado = generador.generarUpdate(tabla, columnas, colPK);

        // Assert
        assertEquals("UPDATE usuarios SET nombre = ?, email = ? WHERE id = ?", resultado);
    }

    @Test
    @DisplayName("generarUpdate excluye la columna PK del SET")
    void generarUpdate_excluyeColPkDelSet() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        List<String> columnas = Arrays.asList("id", "nombre");
        String tabla = "usuarios";
        String colPK = "id";

        // Act
        String resultado = generador.generarUpdate(tabla, columnas, colPK);

        // Assert
        assertEquals("UPDATE usuarios SET nombre = ? WHERE id = ?", resultado);
    }

    @Test
    @DisplayName("generarUpdate con solo la columna PK lanza IllegalArgumentException")
    void generarUpdate_conSoloColumnaPk_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarUpdate("usuarios", Arrays.asList("id"), "id"),
                "al menos una columna");
    }

    @Test
    @DisplayName("generarUpdate con clave primaria nula lanza IllegalArgumentException")
    void generarUpdate_conClavePrimariaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarUpdate("usuarios", Arrays.asList("id", "nombre"), null),
                "clave primaria");
    }

    @Test
    @DisplayName("generarUpdate con columnas vacias lanza IllegalArgumentException")
    void generarUpdate_conColumnasVacias_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarUpdate("usuarios", Collections.emptyList(), "id"),
                "columnas");
    }

    // ==================== generarInsertPlantilla ====================

    @Test
    @DisplayName("generarInsertPlantilla usa los nombres de columna de la Tabla")
    void generarInsertPlantilla_conTablaValida_generaInsertConPlaceholders() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        Tabla usuarios = tabla("usuarios", columna("id", true), columna("nombre", false));

        // Act
        String resultado = generador.generarInsertPlantilla(usuarios);

        // Assert
        assertEquals("INSERT INTO usuarios (id, nombre) VALUES (?, ?)", resultado);
    }

    @Test
    @DisplayName("generarInsertPlantilla con tabla nula lanza IllegalArgumentException")
    void generarInsertPlantilla_conTablaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarInsertPlantilla(null), "tabla");
    }

    @Test
    @DisplayName("generarInsertPlantilla con tabla sin columnas lanza IllegalArgumentException")
    void generarInsertPlantilla_conTablaSinColumnas_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        Tabla sinColumnas = new Tabla("usuarios", "public", Collections.emptyList());

        assertLanzaIae(() -> generador.generarInsertPlantilla(sinColumnas), "columnas");
    }

    @Test
    @DisplayName("generarInsertPlantilla con una columna nula lanza IllegalArgumentException")
    void generarInsertPlantilla_conColumnaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        Tabla conNula = new Tabla("usuarios", "public", Arrays.asList(columna("id", true), null));

        assertLanzaIae(() -> generador.generarInsertPlantilla(conNula), "metadatos");
    }

    // ==================== generarUpdatePlantilla ====================

    @Test
    @DisplayName("generarUpdatePlantilla excluye la PK del SET y la usa en el WHERE")
    void generarUpdatePlantilla_conTablaValida_generaUpdateConPkEnWhere() {
        // Arrange
        GeneradorSQL generador = new GeneradorSQL();
        Tabla usuarios = tabla("usuarios",
                columna("id", true), columna("nombre", false), columna("email", false));

        // Act
        String resultado = generador.generarUpdatePlantilla(usuarios);

        // Assert
        assertEquals("UPDATE usuarios SET nombre = ?, email = ? WHERE id = ?", resultado);
    }

    @Test
    @DisplayName("generarUpdatePlantilla sin clave primaria lanza IllegalArgumentException")
    void generarUpdatePlantilla_sinClavePrimaria_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        Tabla sinPk = tabla("usuarios", columna("nombre", false), columna("email", false));

        assertLanzaIae(() -> generador.generarUpdatePlantilla(sinPk), "clave primaria");
    }

    @Test
    @DisplayName("generarUpdatePlantilla con clave primaria compuesta lanza IllegalArgumentException")
    void generarUpdatePlantilla_conClavePrimariaCompuesta_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        Tabla compuesta = tabla("usuarios", columna("id", true), columna("codigo", true), columna("nombre", false));

        assertLanzaIae(() -> generador.generarUpdatePlantilla(compuesta), "compuestas");
    }

    @Test
    @DisplayName("generarUpdatePlantilla con solo la columna PK lanza IllegalArgumentException")
    void generarUpdatePlantilla_conSoloColumnaPk_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();
        Tabla soloPk = tabla("usuarios", columna("id", true));

        assertLanzaIae(() -> generador.generarUpdatePlantilla(soloPk), "al menos una columna");
    }

    @Test
    @DisplayName("generarUpdatePlantilla con tabla nula lanza IllegalArgumentException")
    void generarUpdatePlantilla_conTablaNula_lanzaIllegalArgumentException() {
        GeneradorSQL generador = new GeneradorSQL();

        assertLanzaIae(() -> generador.generarUpdatePlantilla(null), "tabla");
    }
}
