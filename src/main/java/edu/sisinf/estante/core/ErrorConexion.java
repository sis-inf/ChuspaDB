package edu.sisinf.chuspadb.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
/**
 * Excepcion lanzada cuando falla un intento de conexion a la base de datos.
 * Ejemplos: credenciales invalidas, host inalcanzable, puerto incorrecto.
 */
public class ErrorConexion extends ErrorChuspaDB {
    private static final Logger logger = LoggerFactory.getLogger(ErrorConexion.class);

    public ErrorConexion(String message) {
        super(validarMensaje(message));
        logger.debug("Instanciada ErrorConexion con mensaje: {}", getMessage());
    }

    public ErrorConexion(String message, Throwable cause) {
        super(validarMensaje(message), validarCausa(cause));
        logger.debug("Instanciada ErrorConexion con mensaje '{}' y causa '{}': {}",
                getMessage(), cause.getClass().getSimpleName(), cause.getMessage());
    }

    public static void validarParametrosConexion(String host, int puerto) throws ErrorConexion {
        if (host == null || host.isBlank()) {
            logger.warn("Validacion fallida en ErrorConexion.validarParametrosConexion: host nulo o vacio.");
            throw new ErrorConexion("El host de conexion a base de datos no puede ser nulo ni estar vacio.");
        }
        if (puerto < 1 || puerto > 65535) {
            logger.warn("Validacion fallida en ErrorConexion.validarParametrosConexion: puerto fuera de rango ({}).", puerto);
            throw new ErrorConexion("El puerto de conexion debe estar entre 1 y 65535 (recibido: " + puerto + ").");
        }
    }

    public String obtenerDetalleCompleto() {
        Throwable causa = getCause();
        if (causa instanceof SQLException sqlEx) {
            String estado = (sqlEx.getSQLState() != null && !sqlEx.getSQLState().isBlank())
                    ? sqlEx.getSQLState()
                    : "N/A";
            return getMessage() + " [SQLState=" + estado + ", ErrorCode=" + sqlEx.getErrorCode() + "]";
        }
        if (causa != null && causa.getMessage() != null && !causa.getMessage().isBlank()) {
            return getMessage() + " (Causa: " + causa.getMessage() + ")";
        }
        return getMessage();
    }

    private static String validarMensaje(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("El mensaje de ErrorConexion no puede ser nulo ni estar vacio.");
        }
        return message.trim();
    }

    private static Throwable validarCausa(Throwable cause) {
        if (cause == null) {
            throw new IllegalArgumentException("La causa de ErrorConexion no puede ser nula.");
        }
        return cause;
    }
}
