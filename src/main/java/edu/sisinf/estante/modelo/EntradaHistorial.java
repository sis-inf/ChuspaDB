package edu.sisinf.chuspadb.modelo;

import java.util.Objects;

/**
 * Registro de una query ejecutada en la sesión.
 *
 * <p>La igualdad entre entradas considera todos sus componentes.
 * {@code baseDatos} es obligatoria y no puede ser null; {@code query}
 * se admite null por compatibilidad, y {@code toString} lo tolera.
 *
 * @param timestamp   momento en que se ejecutó la query (Unix ms)
 * @param query       sentencia SQL ejecutada
 * @param baseDatos   nombre de la base de datos o conexión activa (no puede ser null)
 * @param duracionMs  tiempo de ejecución en milisegundos
 * @param exitosa     indica si la query se ejecutó sin errores
 */
public record EntradaHistorial(
        long timestamp,
        String query,
        String baseDatos,
        long duracionMs,
        boolean exitosa
) {

    private static final int MAX_QUERY_EN_TEXTO = 80;

    public EntradaHistorial {
        Objects.requireNonNull(baseDatos, "baseDatos no puede ser null");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EntradaHistorial otra)) {
            return false;
        }
        return timestamp == otra.timestamp
                && duracionMs == otra.duracionMs
                && exitosa == otra.exitosa
                && Objects.equals(query, otra.query)
                && baseDatos.equals(otra.baseDatos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp, query, baseDatos, duracionMs, exitosa);
    }

    @Override
    public String toString() {
        String resumen = query == null
                ? "null"
                : query.length() > MAX_QUERY_EN_TEXTO
                        ? query.substring(0, MAX_QUERY_EN_TEXTO) + "..."
                        : query;
        return "EntradaHistorial[timestamp=" + timestamp
                + ", query=" + resumen
                + ", baseDatos=" + baseDatos
                + ", duracionMs=" + duracionMs
                + ", exitosa=" + exitosa + "]";
    }
}
