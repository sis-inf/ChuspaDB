package edu.sisinf.chuspadb.modelo;

import java.util.Objects;

/**
 * Metadatos inmutables de una columna de tabla.
 *
 * <p>{@code nombre} y {@code tipoSQL} son obligatorios; {@code tamano} y
 * {@code valorDefault} pueden ser nulos.</p>
 */
public record ColumnaInfo(
        String nombre,
        String tipoSQL,
        boolean nullable,
        Integer tamano,
        String valorDefault,
        boolean esPrimaryKey
) {

    public ColumnaInfo {
        Objects.requireNonNull(nombre, "nombre no puede ser nulo");
        Objects.requireNonNull(tipoSQL, "tipoSQL no puede ser nulo");
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof ColumnaInfo that)) {
            return false;
        }
        return nullable == that.nullable
                && esPrimaryKey == that.esPrimaryKey
                && nombre.equals(that.nombre)
                && tipoSQL.equals(that.tipoSQL)
                && Objects.equals(tamano, that.tamano)
                && Objects.equals(valorDefault, that.valorDefault);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre, tipoSQL, nullable, tamano, valorDefault, esPrimaryKey);
    }

    @Override
    public String toString() {
        return "ColumnaInfo[nombre=" + nombre
                + ", tipoSQL=" + tipoSQL
                + ", nullable=" + nullable
                + ", tamano=" + tamano
                + ", valorDefault=" + valorDefault
                + ", esPrimaryKey=" + esPrimaryKey + "]";
    }
}
