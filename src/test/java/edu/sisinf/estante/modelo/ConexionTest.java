package edu.sisinf.chuspadb.modelo;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConexionTest {

    private static Conexion crearConexion() {
        return new Conexion("Original", "localhost", 3306, "testdb", "root", "1234");
    }

    private static TipoMotor motorDistintoDeMysql() {
        return Arrays.stream(TipoMotor.values())
                .filter(motor -> motor != TipoMotor.MYSQL)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void copiarCreaCopiaConNombreDistinto() {
        Conexion original = new Conexion(
                "Original",
                "localhost",
                3306,
                "testdb",
                "root",
                "1234"
        );

        Conexion copia = original.copiar("Copia");

        assertEquals("Copia", copia.getNombre());
        assertEquals(original.getHost(), copia.getHost());
        assertEquals(original.getPuerto(), copia.getPuerto());
        assertEquals(original.getBasedatos(), copia.getBasedatos());
        assertEquals(original.getUsuario(), copia.getUsuario());
        assertNotSame(original, copia);
    }

    @Test
    void modificarCopiaNoAfectaOriginal() {
        Conexion original = new Conexion(
                "Original",
                "localhost",
                3306,
                "testdb",
                "root",
                "1234"
        );

        original.getEtiquetas().add("produccion");

        Conexion copia = original.copiar("Copia");

        copia.setHost("192.168.1.10");
        copia.getEtiquetas().add("desarrollo");

        assertEquals("localhost", original.getHost());
        assertEquals(1, original.getEtiquetas().size());
        assertFalse(original.getEtiquetas().contains("desarrollo"));
    }

    @Test
    void etiquetasFuncionanCorrectamente() {
        Conexion conexion = new Conexion();

        conexion.getEtiquetas().add("mysql");
        conexion.getEtiquetas().add("local");

        assertEquals(2, conexion.getEtiquetas().size());
        assertTrue(conexion.getEtiquetas().contains("mysql"));
        assertTrue(conexion.getEtiquetas().contains("local"));
    }

    @Test
    void copiarConNombreNullLanzaExcepcion() {
        Conexion conexion = new Conexion();

        assertThrows(
                IllegalArgumentException.class,
                () -> conexion.copiar(null)
        );
    }

    @Test
    void copiarConNombreVacioLanzaExcepcion() {
        Conexion conexion = new Conexion();

        assertThrows(
                IllegalArgumentException.class,
                () -> conexion.copiar("")
        );
    }

    // ---------- Constructor con argumentos ----------

    @Test
    void constructorConNombreNuloLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion(null, "localhost", 3306, "db", "root", "1234"));

        assertEquals("El nombre no puede ser nulo", ex.getMessage());
    }

    @Test
    void constructorConHostNuloLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion("n", null, 3306, "db", "root", "1234"));

        assertEquals("El host no puede ser nulo", ex.getMessage());
    }

    @Test
    void constructorConPuertoNuloLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion("n", "localhost", null, "db", "root", "1234"));

        assertEquals("El puerto no puede ser nulo", ex.getMessage());
    }

    @Test
    void constructorConBaseDatosNulaLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion("n", "localhost", 3306, null, "root", "1234"));

        assertEquals("La base de datos no puede ser nula", ex.getMessage());
    }

    @Test
    void constructorConUsuarioNuloLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion("n", "localhost", 3306, "db", null, "1234"));

        assertEquals("El usuario no puede ser nulo", ex.getMessage());
    }

    @Test
    void constructorConPasswordNuloLanzaNullPointerException() {
        NullPointerException ex = assertThrows(NullPointerException.class,
                () -> new Conexion("n", "localhost", 3306, "db", "root", null));

        assertNotNull(ex.getMessage());
    }

    @Test
    void constructorConValoresValidosAsignaTodosLosCampos() {
        Conexion conexion = crearConexion();

        assertEquals("Original", conexion.getNombre());
        assertEquals("localhost", conexion.getHost());
        assertEquals(Integer.valueOf(3306), conexion.getPuerto());
        assertEquals("testdb", conexion.getBasedatos());
        assertEquals("root", conexion.getUsuario());
        assertEquals("1234", conexion.getPassword());
        assertNull(conexion.getId());
        assertFalse(conexion.isUsarSSL());
        assertNotNull(conexion.getEtiquetas());
        assertTrue(conexion.getEtiquetas().isEmpty());
    }

    // ---------- Valores por defecto ----------

    @Test
    void constructorVacioDejaCamposSinValorYEtiquetasVacias() {
        Conexion conexion = new Conexion();

        assertNull(conexion.getId());
        assertNull(conexion.getNombre());
        assertNull(conexion.getHost());
        assertNull(conexion.getPuerto());
        assertNull(conexion.getBasedatos());
        assertNull(conexion.getUsuario());
        assertNull(conexion.getPassword());
        assertNull(conexion.getTipoMotor());
        assertFalse(conexion.isUsarSSL());
        assertNotNull(conexion.getEtiquetas());
        assertTrue(conexion.getEtiquetas().isEmpty());
    }

    // ---------- Etiquetas ----------

    @Test
    void setEtiquetasConNullDejaListaVaciaNoNula() {
        Conexion conexion = new Conexion();
        conexion.getEtiquetas().add("x");

        conexion.setEtiquetas(null);

        assertNotNull(conexion.getEtiquetas());
        assertTrue(conexion.getEtiquetas().isEmpty());
    }

    @Test
    void setEtiquetasConListaAsignaLaMismaLista() {
        Conexion conexion = new Conexion();
        List<String> etiquetas = new ArrayList<>(List.of("a", "b"));

        conexion.setEtiquetas(etiquetas);

        assertSame(etiquetas, conexion.getEtiquetas());
        assertEquals(2, conexion.getEtiquetas().size());
    }

    // ---------- setTipoMotor y puerto ----------

    @Test
    void setTipoMotorMysqlFijaPuerto3306() {
        Conexion conexion = new Conexion();
        conexion.setPuerto(5432);

        conexion.setTipoMotor(TipoMotor.MYSQL);

        assertEquals(TipoMotor.MYSQL, conexion.getTipoMotor());
        assertEquals(Integer.valueOf(3306), conexion.getPuerto());
    }

    @Test
    void setTipoMotorDistintoDeMysqlDejaPuertoNulo() {
        Conexion conexion = crearConexion();
        TipoMotor otro = motorDistintoDeMysql();

        conexion.setTipoMotor(otro);

        assertEquals(otro, conexion.getTipoMotor());
        assertNull(conexion.getPuerto());
    }

    @Test
    void setTipoMotorNuloDejaPuertoNuloYMotorNulo() {
        Conexion conexion = crearConexion();

        conexion.setTipoMotor(null);

        assertNull(conexion.getTipoMotor());
        assertNull(conexion.getPuerto());
    }

    // ---------- equals y hashCode ----------

    @Test
    void conexionesConElMismoIdSonIgualesYTienenMismoHash() {
        Conexion a = crearConexion();
        Conexion b = new Conexion("Otra", "otro-host", 5432, "otrabd", "admin", "xyz");
        a.setId("abc");
        b.setId("abc");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void conexionesConIdDistintoNoSonIguales() {
        Conexion a = crearConexion();
        Conexion b = crearConexion();
        a.setId("abc");
        b.setId("xyz");

        assertNotEquals(a, b);
    }

    @Test
    void conexionesSinIdNoSonIgualesEntreSi() {
        Conexion a = crearConexion();
        Conexion b = crearConexion();

        assertNotEquals(a, b);
    }

    @Test
    void conexionSinIdEsIgualASiMisma() {
        Conexion a = crearConexion();

        assertEquals(a, a);
    }

    @Test
    void equalsConNuloOTipoDistintoDevuelveFalse() {
        Conexion a = crearConexion();
        a.setId("abc");

        assertFalse(a.equals(null));
        assertFalse(a.equals("abc"));
    }

    @Test
    void hashCodeSinIdEsCero() {
        assertEquals(0, new Conexion().hashCode());
    }

    // ---------- toString ----------

    @Test
    void toStringIncluyeDatosPrincipalesPeroNoLaPassword() {
        Conexion conexion = crearConexion();
        conexion.setId("abc");

        String texto = conexion.toString();

        assertTrue(texto.contains("abc"));
        assertTrue(texto.contains("Original"));
        assertTrue(texto.contains("localhost"));
        assertTrue(texto.contains("puerto=3306"));
        assertFalse(texto.contains("1234"));
    }

    @Test
    void toStringDeConexionVaciaNoLanzaExcepcion() {
        Conexion conexion = new Conexion();

        String texto = assertDoesNotThrow(conexion::toString);

        assertNotNull(texto);
        assertTrue(texto.contains("id='null'"));
    }

    // ---------- copiar ----------

    @Test
    void copiarConNombreSoloEspaciosLanzaExcepcion() {
        Conexion conexion = crearConexion();

        assertThrows(IllegalArgumentException.class, () -> conexion.copiar("   "));
    }

    @Test
    void copiarConNombreInvalidoNoModificaElOriginal() {
        Conexion conexion = crearConexion();

        assertThrows(IllegalArgumentException.class, () -> conexion.copiar(null));

        assertEquals("Original", conexion.getNombre());
    }

    @Test
    void copiarConservaPasswordSslYTipoMotor() {
        Conexion original = crearConexion();
        original.setTipoMotor(TipoMotor.MYSQL);
        original.setUsarSSL(true);

        Conexion copia = original.copiar("Copia");

        assertEquals("1234", copia.getPassword());
        assertTrue(copia.isUsarSSL());
        assertEquals(TipoMotor.MYSQL, copia.getTipoMotor());
    }

    @Test
    void copiarConservaElPuertoPersonalizadoDelOriginal() {
        Conexion original = crearConexion();
        original.setTipoMotor(TipoMotor.MYSQL);
        original.setPuerto(3307);

        Conexion copia = original.copiar("Copia");

        assertEquals(Integer.valueOf(3307), copia.getPuerto());
    }

    @Test
    void copiarNoCopiaElId() {
        Conexion original = crearConexion();
        original.setId("abc");

        Conexion copia = original.copiar("Copia");

        assertNull(copia.getId());
        assertNotEquals(original, copia);
    }

    @Test
    void copiarConservaElNombreTalCualSinRecortarEspacios() {
        Conexion copia = crearConexion().copiar(" Copia ");

        assertEquals(" Copia ", copia.getNombre());
    }

    @Test
    void copiarCopiaLasEtiquetasEnUnaListaIndependiente() {
        Conexion original = crearConexion();
        original.getEtiquetas().add("produccion");

        Conexion copia = original.copiar("Copia");

        assertEquals(original.getEtiquetas(), copia.getEtiquetas());
        assertNotSame(original.getEtiquetas(), copia.getEtiquetas());
    }

    @Test
    void copiarDeConexionVaciaConNombreValidoNoFalla() {
        Conexion copia = assertDoesNotThrow(() -> new Conexion().copiar("Copia"));

        assertNotNull(copia);
        assertEquals("Copia", copia.getNombre());
        assertNull(copia.getHost());
        assertNull(copia.getPuerto());
        assertTrue(copia.getEtiquetas().isEmpty());
    }
}
