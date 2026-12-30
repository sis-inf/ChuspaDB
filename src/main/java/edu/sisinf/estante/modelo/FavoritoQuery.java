package edu.sisinf.chuspadb.modelo;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * Representa una consulta favorita guardada por el usuario.
 * Estructura de tipo record para garantizar la inmutabilidad de los datos.
 *
 * <p>La identidad del modelo se define por {@code nombre}, {@code sql} y {@code motor}.
 * La {@code fechaCreacion} es metadato y no participa en equals/hashCode.</p>
 */
public record FavoritoQuery(
    String nombre,
    String sql,
    String motor,
    LocalDateTime fechaCreacion
) {

    private static final int MAX_SQL_TO_STRING = 50;

    public FavoritoQuery {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío");
        }
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("La consulta SQL no puede estar vacía");
        }
        if (motor == null || motor.isBlank()) {
            throw new IllegalArgumentException("El motor de base de datos no puede estar vacío");
        }
        nombre = nombre.trim();
        sql = sql.trim();
        motor = motor.trim();
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    private String motorNormalizado() {
        return motor.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FavoritoQuery otro)) {
            return false;
        }
        return nombre.equals(otro.nombre)
            && sql.equals(otro.sql)
            && motorNormalizado().equals(otro.motorNormalizado());
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre, sql, motorNormalizado());
    }

    @Override
    public String toString() {
        String sqlCorto = sql.length() > MAX_SQL_TO_STRING
            ? sql.substring(0, MAX_SQL_TO_STRING) + "..."
            : sql;
        return "FavoritoQuery{"
            + "nombre='" + nombre + '\''
            + ", motor='" + motor + '\''
            + ", sql='" + sqlCorto.replaceAll("\\s+", " ") + '\''
            + ", fechaCreacion=" + fechaCreacion
            + '}';
    }
}
