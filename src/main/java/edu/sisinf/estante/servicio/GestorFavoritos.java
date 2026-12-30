package edu.sisinf.chuspadb.servicio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import edu.sisinf.chuspadb.config.ConfiguracionApp;
import edu.sisinf.chuspadb.modelo.FavoritoQuery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Servicio encargado de gestionar las consultas favoritas,
 * permitiendo organizarlas por categoría y persistirlas en JSON.
 *
 * <p>Los nombres se comparan siempre normalizados (sin espacios
 * extremos y sin distinguir mayúsculas) mediante {@link #clave(String)}.
 */
public class GestorFavoritos {

    private static final Logger LOGGER = LoggerFactory.getLogger(GestorFavoritos.class);
    private static final String CAMPO_CATEGORIA = "categoria";
    private static final String CAMPO_NOMBRE = "nombre";
    private static final String CAMPO_SQL = "sql";
    private static final String CAMPO_MOTOR = "motor";
    private static final String CAMPO_FECHA = "fechaCreacion";

    private final List<FavoritoQuery> favoritos;
    private final Map<String, String> categorias;
    private final File archivoPersistencia;
    private final ObjectMapper mapper;

    /**
     * Crea el gestor y carga los favoritos guardados.
     *
     * @throws UncheckedIOException si el archivo no se puede leer
     * @throws IllegalStateException si el archivo tiene un formato inválido
     */
    public GestorFavoritos() {
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);

        ConfiguracionApp.asegurarDirectorioHome();

        this.archivoPersistencia = ConfiguracionApp.directorioHome()
                .resolve("favoritos.json")
                .toFile();

        this.favoritos = new ArrayList<>();
        this.categorias = new HashMap<>();

        cargarDesdeArchivo();
    }

    public void agregar(FavoritoQuery favorito) {
        agregar(favorito, "");
    }

    public void agregar(FavoritoQuery favorito, String categoria) {
        Objects.requireNonNull(favorito, "El favorito no puede ser nulo");
        String clave = clave(favorito.nombre());

        if (contiene(clave)) {
            throw new IllegalArgumentException(
                    "Ya existe una consulta guardada con el nombre: "
                            + favorito.nombre().trim());
        }

        favoritos.add(favorito);
        String categoriaNormalizada = normalizarCategoria(categoria);
        if (!categoriaNormalizada.isEmpty()) {
            categorias.put(clave, categoriaNormalizada);
        }

        try {
            guardarEnArchivo();
        } catch (RuntimeException e) {
            // Cualquier fallo (serialización o escritura) revierte el estado en memoria
            favoritos.remove(favorito);
            categorias.remove(clave);
            LOGGER.warn("Se revirtió el favorito {} porque falló el guardado", favorito.nombre());
            throw e;
        }

        LOGGER.debug("Favorito agregado: {}", favorito.nombre());
    }

    public void eliminar(String nombre) {
        String clave = clave(nombre);

        int indice = indiceDe(clave);
        if (indice < 0) {
            LOGGER.debug("No se encontró el favorito a eliminar: {}", nombre);
            return;
        }

        FavoritoQuery removido = favoritos.remove(indice);
        String categoriaAnterior = categorias.remove(clave);

        try {
            guardarEnArchivo();
        } catch (RuntimeException e) {
            favoritos.add(indice, removido);
            if (categoriaAnterior != null) {
                categorias.put(clave, categoriaAnterior);
            }
            LOGGER.warn("Se restauró el favorito {} porque falló el guardado", nombre);
            throw e;
        }

        LOGGER.debug("Favorito eliminado: {}", nombre);
    }

    public FavoritoQuery buscar(String nombre) {
        int indice = indiceDe(clave(nombre));
        return indice < 0 ? null : favoritos.get(indice);
    }

    /**
     * Recarga los favoritos desde el archivo y devuelve una copia.
     *
     * @throws UncheckedIOException si el archivo no se puede leer
     * @throws IllegalStateException si el archivo tiene un formato inválido;
     *         en ese caso el estado en memoria no se modifica
     */
    public List<FavoritoQuery> obtenerTodos() {
        cargarDesdeArchivo();
        return new ArrayList<>(favoritos);
    }

    public List<FavoritoQuery> obtenerPorCategoria(String categoria) {
        validarTexto(categoria, "categoria");
        String buscada = categoria.trim();

        return favoritos.stream()
                .filter(f -> buscada.equalsIgnoreCase(
                        categorias.get(clave(f.nombre()))))
                .toList();
    }

    public String obtenerCategoria(FavoritoQuery favorito) {
        Objects.requireNonNull(favorito, "El favorito no puede ser nulo");
        return categorias.getOrDefault(clave(favorito.nombre()), "");
    }

    private void cargarDesdeArchivo() {
        if (!archivoPersistencia.exists() || archivoPersistencia.length() == 0) {
            favoritos.clear();
            categorias.clear();
            LOGGER.debug("No hay archivo de favoritos para cargar");
            return;
        }

        JsonNode datos;
        try {
            datos = mapper.readTree(archivoPersistencia);
        } catch (IOException e) {
            LOGGER.error("No se pudo leer {}", archivoPersistencia, e);
            throw new UncheckedIOException(
                    "Error al leer las consultas favoritas desde JSON", e);
        }

        if (datos == null || !datos.isArray()) {
            throw new IllegalStateException(
                    "El archivo de favoritos no contiene una lista JSON válida");
        }

        List<FavoritoQuery> cargados = new ArrayList<>();
        Map<String, String> categoriasCargadas = new HashMap<>();

        int posicion = 0;
        for (JsonNode nodo : datos) {
            if (!nodo.isObject()) {
                throw new IllegalStateException(
                        "El elemento " + posicion + " del archivo de favoritos no es un objeto JSON");
            }

            ObjectNode favoritoJson = ((ObjectNode) nodo).deepCopy();
            JsonNode categoriaNodo = favoritoJson.remove(CAMPO_CATEGORIA);
            if (categoriaNodo != null && !categoriaNodo.isNull() && !categoriaNodo.isTextual()) {
                throw new IllegalStateException(
                        "La categoría del elemento " + posicion + " debe ser texto");
            }

            FavoritoQuery favorito;
            try {
                favorito = desdeJson(favoritoJson);
            } catch (IllegalArgumentException | DateTimeParseException e) {
                throw new IllegalStateException(
                        "El elemento " + posicion + " del archivo de favoritos es inválido", e);
            }

            String clave = clave(favorito.nombre());
            if (categoriasCargadas.containsKey(clave) || contieneEn(cargados, clave)) {
                throw new IllegalStateException(
                        "El archivo de favoritos tiene el nombre duplicado: " + favorito.nombre());
            }

            cargados.add(favorito);
            String categoria = normalizarCategoria(
                    categoriaNodo == null || categoriaNodo.isNull() ? "" : categoriaNodo.asText());
            if (!categoria.isEmpty()) {
                categoriasCargadas.put(clave, categoria);
            }
            posicion++;
        }

        favoritos.clear();
        favoritos.addAll(cargados);
        categorias.clear();
        categorias.putAll(categoriasCargadas);
        LOGGER.debug("Favoritos cargados: {}", favoritos.size());
    }

    private void guardarEnArchivo() {
        try {
            ArrayNode datos = mapper.createArrayNode();

            for (FavoritoQuery favorito : favoritos) {
                ObjectNode nodo = aJson(favorito);
                nodo.put(CAMPO_CATEGORIA,
                        categorias.getOrDefault(clave(favorito.nombre()), ""));
                datos.add(nodo);
            }

            mapper.writeValue(archivoPersistencia, datos);
            LOGGER.debug("Favoritos guardados en {}", archivoPersistencia);

        } catch (IOException e) {
            LOGGER.error("Error al guardar las consultas favoritas en {}",
                    archivoPersistencia, e);
            throw new UncheckedIOException(
                    "Error al guardar las consultas favoritas en JSON", e);
        }
    }

    /**
     * Convierte un favorito a JSON. La fecha se guarda como texto ISO-8601
     * (por ejemplo 2026-12-03T09:15:30) para no depender del módulo
     * jackson-datatype-jsr310, que no está en el proyecto.
     */
    private ObjectNode aJson(FavoritoQuery favorito) {
        ObjectNode nodo = mapper.createObjectNode();
        nodo.put(CAMPO_NOMBRE, favorito.nombre());
        nodo.put(CAMPO_SQL, favorito.sql());
        nodo.put(CAMPO_MOTOR, favorito.motor());
        nodo.put(CAMPO_FECHA, favorito.fechaCreacion().toString());
        return nodo;
    }

    /** Reconstruye un favorito desde JSON; la fecha se lee en ISO-8601. */
    private static FavoritoQuery desdeJson(ObjectNode nodo) {
        JsonNode fechaNodo = nodo.get(CAMPO_FECHA);
        LocalDateTime fecha = null;
        if (fechaNodo != null && !fechaNodo.isNull()) {
            if (!fechaNodo.isTextual()) {
                throw new IllegalArgumentException("La fecha debe ser texto ISO-8601");
            }
            fecha = LocalDateTime.parse(fechaNodo.asText());
        }
        return new FavoritoQuery(
                textoODefecto(nodo, CAMPO_NOMBRE),
                textoODefecto(nodo, CAMPO_SQL),
                textoODefecto(nodo, CAMPO_MOTOR),
                fecha);
    }

    private static String textoODefecto(ObjectNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        if (valor == null || valor.isNull()) {
            return null;
        }
        if (!valor.isTextual()) {
            throw new IllegalArgumentException("El campo " + campo + " debe ser texto");
        }
        return valor.asText();
    }

    private boolean contiene(String clave) {
        return indiceDe(clave) >= 0;
    }

    private int indiceDe(String clave) {
        for (int i = 0; i < favoritos.size(); i++) {
            if (clave(favoritos.get(i).nombre()).equals(clave)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean contieneEn(List<FavoritoQuery> lista, String clave) {
        return lista.stream().anyMatch(f -> clave(f.nombre()).equals(clave));
    }

    private static String normalizarCategoria(String categoria) {
        return categoria == null ? "" : categoria.trim();
    }

    private static void validarTexto(String valor, String campo) {
        Objects.requireNonNull(valor, "El " + campo + " no puede ser nulo");
        if (valor.isBlank()) {
            throw new IllegalArgumentException("El " + campo + " no puede estar vacío");
        }
    }

    /** Única regla de normalización de nombres usada en toda la clase. */
    private static String clave(String nombre) {
        validarTexto(nombre, "nombre");
        return nombre.trim().toLowerCase(Locale.ROOT);
    }
}
