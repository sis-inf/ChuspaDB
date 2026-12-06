package edu.sisinf.chuspadb.dao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import edu.sisinf.chuspadb.core.ErrorPersistencia;
import edu.sisinf.chuspadb.modelo.Conexion;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repositorio de conexiones persistido en archivo JSON.
 * Soporta etiquetas para organizar conexiones por categoría.
 */
public class RepositorioConexionesJSON
        implements IRepositorioConexiones {

    private final File archivo;
    private final ObjectMapper objectMapper;

    public RepositorioConexionesJSON(File archivo) {
        this.archivo = archivo;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    @Override
    public List<Conexion> listar() {
        if (!archivo.exists() || archivo.length() == 0) {
            return new ArrayList<>();
        }
        try (InputStream inputStream = new FileInputStream(archivo)) {
            Conexion[] conexiones = objectMapper.readValue(inputStream, Conexion[].class);
            if (conexiones == null) {
                return new ArrayList<>();
            }
            return new ArrayList<>(Arrays.asList(conexiones));
        } catch (IOException e) {
            throw new ErrorPersistencia("Error al leer conexiones del archivo: " + archivo.getAbsolutePath(), e);
        }
    }

    @Override
    public Optional<Conexion> buscarPorId(String id) {
        return listar()
                .stream()
                .filter(c -> Objects.equals(c.getId(), id))
                .findFirst();
    }

    /**
     * Retorna todas las conexiones que tienen la etiqueta indicada.
     * Conexiones sin etiquetas no se incluyen en el resultado.
     *
     * @param etiqueta etiqueta a buscar (ej. "produccion", "desarrollo")
     * @return lista de conexiones que contienen la etiqueta
     */
    public List<Conexion> getConexionesPorEtiqueta(String etiqueta) {
        return listar()
                .stream()
                .filter(c -> c.getEtiquetas() != null
                        && c.getEtiquetas().contains(etiqueta))
                .collect(Collectors.toList());
    }

    @Override
    public Conexion guardar(Conexion conexion) throws ErrorPersistencia {
        if (conexion == null) {
            throw new ErrorPersistencia("No se puede guardar una conexión nula");
        }
        if (conexion.getId() == null || conexion.getId().isBlank()) {
            conexion.setId(UUID.randomUUID().toString());
        }
        List<Conexion> conexiones = listar();
        conexiones.add(conexion);
        persistir(conexiones);
        return conexion;
    }

    @Override
    public void actualizar(Conexion conexion) throws ErrorPersistencia {
        if (conexion == null) {
            throw new ErrorPersistencia("No se puede actualizar una conexión nula");
        }
        List<Conexion> conexiones = listar();
        boolean encontrada = false;
        for (int i = 0; i < conexiones.size(); i++) {
            if (Objects.equals(conexiones.get(i).getId(), conexion.getId())) {
                conexiones.set(i, conexion);
                encontrada = true;
                break;
            }
        }
        if (!encontrada) {
            throw new ErrorPersistencia(
                    "No existe una conexion con id: " + conexion.getId());
        }
        persistir(conexiones);
    }

    @Override
    public void eliminar(String id) throws ErrorPersistencia {
        List<Conexion> conexiones = listar();
        boolean eliminada = conexiones.removeIf(c -> Objects.equals(c.getId(), id));
        if (!eliminada) {
            throw new ErrorPersistencia(
                    "No existe una conexion con id: " + id);
        }
        persistir(conexiones);
    }

    private void persistir(List<Conexion> conexiones) {
        File directorioPadre = archivo.getParentFile();
        if (directorioPadre != null && !directorioPadre.exists() && !directorioPadre.mkdirs()) {
            throw new ErrorPersistencia(
                    "No se pudo crear el directorio padre para el archivo JSON: " + directorioPadre.getAbsolutePath());
        }
        try (OutputStream outputStream = new FileOutputStream(archivo)) {
            objectMapper.writeValue(outputStream, conexiones);
        } catch (IOException e) {
            throw new ErrorPersistencia("Error al guardar conexiones", e);
        }
    }
}
