package edu.sisinf.chuspadb.servicio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.modelo.EntradaHistorial;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servicio que conserva en disco las últimas 50 queries ejecutadas.
 *
 * Usa política FIFO: cuando se supera el límite, la entrada más antigua
 * es descartada automáticamente.
 */
public class HistorialQuerys {

    private static final Logger LOGGER = Logger.getLogger(HistorialQuerys.class.getName());
    private static final int LIMITE = 50;
    private static final String ARCHIVO = "historial.json";

    private final Deque<EntradaHistorial> historial = new ArrayDeque<>();
    private final Path archivo = ConfiguracionApp.resolverArchivoEnHome(ARCHIVO);
    private final ObjectMapper mapper = new ObjectMapper();

    public HistorialQuerys() {
        cargar();
    }

    /**
     * Agrega una nueva entrada al historial marcada como exitosa.
     *
     * @param query      sentencia SQL ejecutada
     * @param baseDatos  nombre de la base de datos o conexión activa
     * @param duracionMs tiempo de ejecución en milisegundos
     */
    public void agregar(String query, String baseDatos, long duracionMs) {
        agregar(query, baseDatos, duracionMs, true);
    }

    /**
     * Agrega una nueva entrada al historial con indicador de éxito.
     *
     * @param query      sentencia SQL ejecutada
     * @param baseDatos  nombre de la base de datos o conexión activa
     * @param duracionMs tiempo de ejecución en milisegundos
     * @param exitosa    indica si la query se ejecutó sin errores
     */
    public void agregar(String query, String baseDatos, long duracionMs, boolean exitosa) {
        if (query == null || query.isBlank()) {
            LOGGER.log(Level.WARNING, "Intento de registrar una query nula o vacía.");
            throw new IllegalArgumentException("La sentencia SQL (query) no puede ser nula ni estar vacía.");
        }
        if (baseDatos == null || baseDatos.isBlank()) {
            LOGGER.log(Level.WARNING, "Intento de registrar una query sin nombre de base de datos válido.");
            throw new IllegalArgumentException("El nombre de la base de datos no puede ser nulo ni estar vacío.");
        }
        if (duracionMs < 0) {
            LOGGER.log(Level.WARNING, "Duración negativa recibida al registrar query: {0} ms", duracionMs);
            throw new IllegalArgumentException("La duración en milisegundos no puede ser negativa.");
        }
        
        Deque<EntradaHistorial> siguiente = new ArrayDeque<>(historial);
        if (siguiente.size() >= LIMITE) {
            EntradaHistorial descartada = siguiente.pollFirst();
            LOGGER.log(Level.FINE, "Límite de historial alcanzado ({0}). Entrada más antigua descartada: {1}",
                    new Object[]{LIMITE, descartada});
        }

        EntradaHistorial nuevaEntrada = new EntradaHistorial(
                System.currentTimeMillis(),
                query.trim(),
                baseDatos.trim(),
                duracionMs,
                exitosa
        );
        siguiente.addLast(nuevaEntrada);
        persistir(siguiente);
        historial.clear();
        historial.addAll(siguiente);
        LOGGER.log(Level.FINE, "Query registrada en historial para base de datos ''{0}'' (duración: {1} ms, exitosa: {2})",
                new Object[]{baseDatos.trim(), duracionMs, exitosa});
    }

    /**
     * Retorna todas las entradas del historial en orden cronológico.
     *
     * @return lista de entradas del historial
     */
    public List<EntradaHistorial> obtenerTodos() {
        LOGGER.log(Level.FINE, "Consultando todas las entradas del historial (total: {0})", historial.size());
        return new ArrayList<>(historial);
    }

    /**
     * Retorna la última entrada del historial.
     *
     * @return última entrada, o null si el historial está vacío
     */
    public EntradaHistorial obtenerUltimo() {
        LOGGER.log(Level.FINE, "Consultando la última entrada del historial.");
        return historial.peekLast();
    }

    /**
     * Vacía el historial completamente.
     */
    public void limpiar() {
        int totalPrevio = historial.size();
        persistir(new ArrayDeque<>());
        historial.clear();
        LOGGER.log(Level.FINE, "Historial de queries limpiado ({0} entradas eliminadas).", totalPrevio);
    }

    private void cargar() {
        if (Files.notExists(archivo)) {
            return;
        }
        if (!Files.exists(archivo)) {
            throw new ErrorPersistencia("No se puede acceder al archivo de historial: " + archivo);
        }
        try {
            JsonNode raiz = mapper.readTree(archivo.toFile());
            if (raiz == null || !raiz.isArray()) {
                throw new ErrorPersistencia("El archivo de historial no contiene una lista JSON válida: " + archivo);
            }
            for (JsonNode nodo : raiz) {
                if (!nodo.isObject()
                        || !entero(nodo, "timestamp")
                        || !texto(nodo, "query")
                        || !texto(nodo, "baseDatos")
                        || !entero(nodo, "duracionMs")
                        || nodo.get("duracionMs").longValue() < 0
                        || nodo.get("exitosa") == null
                        || !nodo.get("exitosa").isBoolean()) {
                    throw new ErrorPersistencia("El archivo de historial contiene una entrada inválida: " + archivo);
                }
                if (historial.size() >= LIMITE) {
                    historial.pollFirst();
                }
                historial.addLast(new EntradaHistorial(
                        nodo.get("timestamp").longValue(),
                        nodo.get("query").textValue(),
                        nodo.get("baseDatos").textValue(),
                        nodo.get("duracionMs").longValue(),
                        nodo.get("exitosa").booleanValue()));
            }
        } catch (IOException e) {
            throw new ErrorPersistencia("No se pudo leer el archivo de historial: " + archivo, e);
        }
    }

    private static boolean entero(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor != null && valor.isIntegralNumber() && valor.canConvertToLong();
    }

    private static boolean texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor != null && valor.isTextual() && !valor.textValue().isBlank();
    }

    private void persistir(Deque<EntradaHistorial> entradas) {
        Path temporal = null;
        try {
            Files.createDirectories(archivo.getParent());
            temporal = Files.createTempFile(archivo.getParent(), "historial-", ".tmp");
            ArrayNode datos = mapper.createArrayNode();
            for (EntradaHistorial entrada : entradas) {
                ObjectNode nodo = datos.addObject();
                nodo.put("timestamp", entrada.timestamp());
                nodo.put("query", entrada.query());
                nodo.put("baseDatos", entrada.baseDatos());
                nodo.put("duracionMs", entrada.duracionMs());
                nodo.put("exitosa", entrada.exitosa());
            }
            mapper.writeValue(temporal.toFile(), datos);
            Files.move(temporal, archivo,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ErrorPersistencia("No se pudo guardar el archivo de historial: " + archivo, e);
        } finally {
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "No se pudo eliminar el archivo temporal del historial: " + temporal, e);
                }
            }
        }
    }
    
    /**
     * Retorna solo las entradas que coincidan con la base de datos indicada,
     * ignorando mayúsculas y minúsculas.
     *
     * @param baseDatos nombre de la base de datos a filtrar
     * @return lista filtrada de entradas del historial
     */
    public List<EntradaHistorial> obtenerPorBaseDatos(String baseDatos) {
        if (baseDatos == null || baseDatos.isBlank()) {
            LOGGER.log(Level.WARNING, "Se solicitó filtrar historial con un nombre de base de datos nulo o vacío.");
            throw new IllegalArgumentException("El nombre de la base de datos a filtrar no puede ser nulo ni estar vacío.");
        }

        String baseLimpia = baseDatos.trim();
        List<EntradaHistorial> filtradas = new ArrayList<>();
        for (EntradaHistorial entrada : historial) {
            if (entrada != null && baseLimpia.equalsIgnoreCase(entrada.baseDatos())) {
                filtradas.add(entrada);
            }
        }
        LOGGER.log(Level.FINE, "Filtrado por base de datos ''{0}'' completado: {1} coincidencias.",
                new Object[]{baseLimpia, filtradas.size()});
        return filtradas;
    }

    /**
     * Retorna solo las entradas cuyo campo exitosa sea true.
     *
     * @return lista filtrada de entradas exitosas
     */
    public List<EntradaHistorial> obtenerSoloExitosas() {
        List<EntradaHistorial> filtradas = new ArrayList<>();
        for (EntradaHistorial entrada : historial) {
            if (entrada != null && entrada.exitosa()) {
                filtradas.add(entrada);
            }
        }
        LOGGER.log(Level.FINE, "Consulta de queries exitosas completada: {0} coincidencias.", filtradas.size());
        return filtradas;
    }
}
