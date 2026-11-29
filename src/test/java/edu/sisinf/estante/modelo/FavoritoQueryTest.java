package edu.sisinf.chuspadb.modelo;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FavoritoQueryTest {

    @Test
    void creacionExitosaConParametrosValidos() {
        LocalDateTime fecha = LocalDateTime.of(2024, 1, 1, 0, 0);

        FavoritoQuery favorito = new FavoritoQuery(
                "Favorito1",
                "SELECT 1",
                "MySQL",
                fecha
        );

        assertNotNull(favorito);
        assertEquals("Favorito1", favorito.nombre());
        assertEquals("SELECT 1", favorito.sql());
        assertEquals("MySQL", favorito.motor());
        assertEquals(fecha, favorito.fechaCreacion());
    }

    @Test
    void fechaCreacionNulaSeInicializaConValorNoNulo() {
        FavoritoQuery favorito = new FavoritoQuery(
                "Favorito1",
                "SELECT 1",
                "MySQL",
                null
        );

        assertNotNull(favorito);
        assertNotNull(favorito.fechaCreacion());
    }

    @Test
    void nombreNuloLanzaExcepcion() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery(null, "SELECT 1", "MySQL", null)
        );
        assertNotNull(ex.getMessage());
    }

    @Test
    void nombreVacioOEnBlancoLanzaExcepcion() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("", "SELECT 1", "MySQL", null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("   ", "SELECT 1", "MySQL", null)
        );
    }

    @Test
    void sqlNuloLanzaExcepcion() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", null, "MySQL", null)
        );
        assertNotNull(ex.getMessage());
    }

    @Test
    void sqlVacioOEnBlancoLanzaExcepcion() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", "", "MySQL", null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", "   ", "MySQL", null)
        );
    }

    @Test
    void motorNuloLanzaExcepcion() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", "SELECT 1", null, null)
        );
        assertNotNull(ex.getMessage());
    }

    @Test
    void motorVacioOEnBlancoLanzaExcepcion() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", "SELECT 1", "", null)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new FavoritoQuery("Favorito1", "SELECT 1", "   ", null)
        );
    }

    @Test
    void dosInstanciasConLosMismosValoresDebenSerIguales() {
        LocalDateTime fecha = LocalDateTime.of(2025, 6, 15, 10, 30);
        FavoritoQuery primero = new FavoritoQuery("ConsultaUsuarios", "SELECT * FROM usuarios", "PostgreSQL", fecha);
        FavoritoQuery segundo = new FavoritoQuery("ConsultaUsuarios", "SELECT * FROM usuarios", "PostgreSQL", fecha);

        assertNotNull(primero);
        assertNotNull(segundo);
        assertEquals(primero, segundo);
        assertEquals(primero.hashCode(), segundo.hashCode());
    }

    @Test
    void debeDistinguirInstanciasConDiferentesCampos() {
        LocalDateTime fechaBase = LocalDateTime.of(2025, 6, 15, 10, 30);
        FavoritoQuery base = new FavoritoQuery("ConsultaUsuarios", "SELECT * FROM usuarios", "PostgreSQL", fechaBase);

        assertNotEquals(base, new FavoritoQuery("OtroNombre", "SELECT * FROM usuarios", "PostgreSQL", fechaBase));
        assertNotEquals(base, new FavoritoQuery("ConsultaUsuarios", "SELECT id FROM usuarios", "PostgreSQL", fechaBase));
        assertNotEquals(base, new FavoritoQuery("ConsultaUsuarios", "SELECT * FROM usuarios", "SQLite", fechaBase));
        assertNotEquals(base, new FavoritoQuery("ConsultaUsuarios", "SELECT * FROM usuarios", "PostgreSQL", fechaBase.plusMinutes(1)));
        assertNotEquals(base, null);
        assertNotEquals(base, "objeto_distinto");
    }

    @Test
    void toStringDebeIncluirNombreSqlYMotor() {
        LocalDateTime fecha = LocalDateTime.of(2025, 6, 15, 10, 30);
        FavoritoQuery favorito = new FavoritoQuery("ReporteMensual", "SELECT COUNT(*) FROM ventas", "MySQL", fecha);

        String representacion = favorito.toString();
        assertNotNull(representacion);
        assertTrue(representacion.contains("ReporteMensual"));
        assertTrue(representacion.contains("SELECT COUNT(*) FROM ventas"));
        assertTrue(representacion.contains("MySQL"));
    }

    @Test
    void debeAceptarFechasLimiteYConsultasSqlMultilinea() {
        String sqlMultilinea = "SELECT u.id, u.nombre\nFROM usuarios u\nWHERE u.activo = 1\nORDER BY u.id DESC;";

        FavoritoQuery conFechaMinima = assertDoesNotThrow(
                () -> new FavoritoQuery("LimiteMin", sqlMultilinea, "PostgreSQL", LocalDateTime.MIN)
        );
        FavoritoQuery conFechaMaxima = assertDoesNotThrow(
                () -> new FavoritoQuery("LimiteMax", sqlMultilinea, "PostgreSQL", LocalDateTime.MAX)
        );

        assertNotNull(conFechaMinima);
        assertEquals(LocalDateTime.MIN, conFechaMinima.fechaCreacion());
        assertEquals(sqlMultilinea, conFechaMinima.sql());

        assertNotNull(conFechaMaxima);
        assertEquals(LocalDateTime.MAX, conFechaMaxima.fechaCreacion());
        assertNotEquals(conFechaMinima, conFechaMaxima);
    }
}
