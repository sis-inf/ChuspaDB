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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Servicio encargado de gestionar las consultas favoritas,
 * permitiendo organizarlas por categoría y persistirlas en JSON.
 */
public class GestorFavoritos {

    private static final Logger LOGGER = LoggerFactory.getLogger(GestorFavoritos.class);

    private final List<FavoritoQuery> favoritos;
    private final Map<String, String> categorias;
    private final File archivoPersistencia;
    private final ObjectMapper mapper;

    public GestorFavoritos() {
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);

        ConfiguracionApp.asegurarDirectorioHome();

        this.archivoPersistencia = ConfiguracionApp.directorioHome()
                .resolve("favoritos.json")
                .toFile();

        this.favoritos = new ArrayList<>();
        this.categorias = new HashMap<>();

        obtenerTodos();
    }

    public void agregar(FavoritoQuery favorito) {
        agregar(favorito, "");
    }

    public void agregar(FavoritoQuery favorito, String categoria) {
        Objects.requireNonNull(favorito, "El favorito no puede ser nulo");

        if (buscar(favorito.nombre()) != null) {
            throw new IllegalArgumentException(
                    "Ya existe una consulta guardada con el nombre: "
                            + favorito.nombre());
        }

        favoritos.add(favorito);

        if (categoria != null && !categoria.isBlank()) {
            categorias.put(clave(favorito.nombre()), categoria.trim());
        }

        try {
            guardarEnArchivo();
        } catch (UncheckedIOException e) {
            favoritos.remove(favorito);
            categorias.remove(clave(favorito.nombre()));
            throw e;
        }

        LOGGER.debug("Favorito agregado: {}", favorito.nombre());
    }

    public void eliminar(String nombre) {
        validarTexto(nombre, "nombre");

        boolean removido = favoritos.removeIf(
                f -> f.nombre().equalsIgnoreCase(nombre.trim()));

        categorias.remove(clave(nombre));

        if (removido) {
            guardarEnArchivo();
            LOGGER.debug("Favorito eliminado: {}", nombre);
        } else {
            LOGGER.debug("No se encontró el favorito a eliminar: {}", nombre);
        }
    }

    public FavoritoQuery buscar(String nombre) {
        validarTexto(nombre, "nombre");

        return favoritos.stream()
                .filter(f -> f.nombre().equalsIgnoreCase(nombre.trim()))
                .findFirst()
                .orElse(null);
    }

    public List<FavoritoQuery> obtenerTodos() {
        favoritos.clear();
        categorias.clear();

        if (!archivoPersistencia.exists()
                || archivoPersistencia.length() == 0) {
            LOGGER.debug("No hay archivo de favoritos para cargar");
            return new ArrayList<>();
        }

        try {
            JsonNode datos = mapper.readTree(archivoPersistencia);

            if (!datos.isArray()) {
                throw new IllegalStateException(
                        "El archivo de favoritos no contiene una lista JSON válida");
            }

            for (JsonNode nodo : datos) {
                String categoria = nodo.has("categoria")
                        ? nodo.get("categoria").asText("")
                        : "";

                ObjectNode favoritoJson = nodo.deepCopy();
                favoritoJson.remove("categoria");

                FavoritoQuery favorito = mapper.treeToValue(
                        favoritoJson, FavoritoQuery.class);

                favoritos.add(favorito);

                if (!categoria.isBlank()) {
                    categorias.put(clave(favorito.nombre()), categoria);
                }
            }

        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            favoritos.clear();
            categorias.clear();
            LOGGER.warn("No se pudieron cargar los favoritos desde {}",
                    archivoPersistencia, e);
            return new ArrayList<>();
        }

        LOGGER.debug("Favoritos cargados: {}", favoritos.size());
        return new ArrayList<>(favoritos);
    }

    public List<FavoritoQuery> obtenerPorCategoria(String categoria) {
        validarTexto(categoria, "categoria");

        return favoritos.stream()
                .filter(f -> categoria.trim().equalsIgnoreCase(
                        categorias.get(clave(f.nombre()))))
                .toList();
    }

    public String obtenerCategoria(FavoritoQuery favorito) {
        Objects.requireNonNull(favorito, "El favorito no puede ser nulo");

        return categorias.getOrDefault(clave(favorito.nombre()), "");
    }

    private void guardarEnArchivo() {
        try {
            ArrayNode datos = mapper.createArrayNode();

            for (FavoritoQuery favorito : favoritos) {
                ObjectNode nodo = mapper.valueToTree(favorito);

                nodo.put("categoria",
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

    private static void validarTexto(String valor, String campo) {
        Objects.requireNonNull(valor, "El " + campo + " no puede ser nulo");
        if (valor.isBlank()) {
            throw new IllegalArgumentException(
                    "El " + campo + " no puede estar vacío");
        }
    }

    private static String clave(String nombre) {
        return nombre.trim().toLowerCase(Locale.ROOT);
    }
}
