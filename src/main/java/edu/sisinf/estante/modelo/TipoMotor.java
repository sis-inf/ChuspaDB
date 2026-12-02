package edu.sisinf.chuspadb.modelo;

import java.util.Objects;

public enum TipoMotor {
    SQLITE("SQLite"),
    MYSQL("MySQL"),
    POSTGRESQL("PostgreSQL");

    private final String nombreVisible;

    TipoMotor(String nombreVisible) {
        Objects.requireNonNull(nombreVisible, "nombreVisible no puede ser nulo");
        if (nombreVisible.isBlank()) {
            throw new IllegalArgumentException("nombreVisible no puede estar vacío");
        }
        this.nombreVisible = nombreVisible;
    }

    public String getNombreVisible() {
        return nombreVisible;
    }

    @Override
    public String toString() {
        return "TipoMotor{" + name() + ", nombreVisible='" + nombreVisible + "'}";
    }
}