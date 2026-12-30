# Estrategia de internacionalización con `ResourceBundle` en JavaFX

Este documento define cómo ChuspaDB pasa de textos embebidos en español a una interfaz internacionalizada con `ResourceBundle`, sin romper la aplicación durante la migración.

Complementa a:

- `src/main/resources/i18n/messages_es.properties`: catálogo en español que ya existe en `dev`.
- `docs/i18n/glosario-localizacion-bd.md`: traducción oficial de cada término (ES ↔ EN).

## 1. Situación actual en `dev`

| Elemento | Estado |
| --- | --- |
| Vistas FXML | 9 archivos en `src/main/resources/fxml/` con textos fijos (`text="Guardar"`, `promptText="Buscar tablas o esquemas..."`). |
| Carga de vistas | `App.java` crea 7 `FXMLLoader` con `new FXMLLoader(url)`, sin `ResourceBundle`. `PanelInfoTabla.fxml` y `PanelHistorial.fxml` todavía no se cargan desde la ventana principal. |
| Controladores | Unas 30 llamadas con texto fijo (`new Label("…")`, `new MenuItem("…")`, `setText("…")`, `setTitle("…")`), sobre todo en `PanelResultadoQueryController`, `BarraEstadoController` y `PanelInfoTablaController`. |
| Catálogo | `i18n/messages_es.properties` (UTF-8, claves con prefijo por vista, marcadores `{0}`). No existe `messages_en.properties` (lo crea el issue #1646) ni un archivo base `messages.properties`. |
| Preferencias | `ConfiguracionApp` solo resuelve rutas en `~/.chuspadb/` (o en la carpeta del JAR en modo portable). No hay archivo de preferencias de usuario. |
| Pruebas | Ningún test de `src/test` carga FXML, así que la migración no rompe la suite actual. |

Diferencias ya detectadas entre FXML y catálogo, que se resuelven al migrar cada vista (el catálogo manda, porque sigue el glosario):

| FXML | Texto actual | Clave del catálogo | Texto del catálogo |
| --- | --- | --- | --- |
| `PanelEstadisticas.fxml` | `Total de queries:` | `estadisticas.total` | `Total de consultas:` |
| `PanelEstadisticas.fxml` | `Queries exitosas:` / `Queries fallidas:` | `estadisticas.exitosas` / `estadisticas.fallidas` | `Consultas exitosas:` / `Consultas fallidas:` |
| `PanelHistorial.fxml` | `Historial de queries` | `historial.titulo` | `Historial de consultas` |
| `DialogoNuevaConexion.fxml` | `Password:` | `conexion.etiqueta.contrasena` | `Contraseña:` |
| `DialogoNuevaConexion.fxml` | `Usar SSL` | (no existe) | se agrega `conexion.etiqueta.ssl=Usar SSL` |

## 2. Arquitectura propuesta

```text
~/.chuspadb/preferencias.properties   idioma=es
              │
              ▼
config/Idioma.java  ── localeActual() ── bundle() ── texto(clave, args...)
              │
              ├──► App.java: new FXMLLoader(url, Idioma.bundle())  → FXML con %clave
              └──► Controladores: Idioma.texto("resultado.estado.filas", n, ms)
              │
              ▼
src/main/resources/i18n/
  messages.properties      (base: español, red de seguridad)
  messages_es.properties   (español)
  messages_en.properties   (inglés, issue #1646)
```

Un único punto de acceso (`Idioma`) evita que cada controlador llame a `ResourceBundle.getBundle` con parámetros distintos.

### 2.1. Clase `Idioma` (paquete `config`)

```java
package edu.sisinf.chuspadb.config;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

public final class Idioma {

    /** Ruta del bundle: src/main/resources/i18n/messages*.properties */
    public static final String BASE = "i18n.messages";

    /** Idiomas con catálogo completo. El primero es el predeterminado. */
    public static final Locale[] SOPORTADOS = { Locale.forLanguageTag("es"), Locale.ENGLISH };

    private static Locale locale = SOPORTADOS[0];
    private static ResourceBundle bundle = cargar(locale);

    private Idioma() { }

    public static synchronized void establecer(Locale nuevo) {
        locale = esSoportado(nuevo) ? nuevo : SOPORTADOS[0];
        bundle = cargar(locale);
    }

    public static synchronized Locale localeActual() { return locale; }

    public static synchronized ResourceBundle bundle() { return bundle; }

    /** Texto simple o parametrizado. Nunca lanza: si falta la clave, devuelve !clave!. */
    public static String texto(String clave, Object... args) {
        String patron;
        try {
            patron = bundle().getString(clave);
        } catch (MissingResourceException e) {
            return "!" + clave + "!";
        }
        if (args == null || args.length == 0) {
            return patron;
        }
        return new MessageFormat(patron, localeActual()).format(args);
    }

    private static ResourceBundle cargar(Locale l) {
        // NoFallbackControl: no salta al Locale del sistema operativo.
        // Si falta messages_en, se usa messages.properties (base), no messages_fr del SO.
        return ResourceBundle.getBundle(BASE, l,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    private static boolean esSoportado(Locale l) {
        if (l == null) {
            return false;
        }
        for (Locale s : SOPORTADOS) {
            if (s.getLanguage().equals(l.getLanguage())) {
                return true;
            }
        }
        return false;
    }
}
```

Notas:

- Desde Java 9 los `.properties` de un `ResourceBundle` se leen en UTF-8, así que las tildes y la `ñ` se escriben tal cual (sin `ñ`).
- El bundle está en el paquete `i18n` del propio módulo `edu.sisinf.chuspadb`. Como lo carga código del mismo módulo y luego se pasa como objeto a `FXMLLoader`, no hace falta agregar `opens i18n` en `module-info.java`.
- `!clave!` hace visible en pantalla una clave faltante sin cerrar la aplicación (solo para textos de controladores; ver §5 para FXML).

### 2.2. `FXMLLoader` con bundle

Hoy (`App.java`):

```java
FXMLLoader loader = new FXMLLoader(recurso);
```

Con i18n:

```java
FXMLLoader loader = new FXMLLoader(recurso, Idioma.bundle());
```

Conviene centralizarlo en un método para no repetir el cambio en los 7 loaders:

```java
private FXMLLoader crearLoader(String rutaFxml) {
    URL recurso = Objects.requireNonNull(getClass().getResource(rutaFxml),
            "No se encontró " + rutaFxml);
    return new FXMLLoader(recurso, Idioma.bundle());
}
```

El título de la ventana también pasa al catálogo:

```java
stage.setTitle(Idioma.texto("ventana.titulo"));
```

### 2.3. Sintaxis `%clave` en FXML

`FXMLLoader` reemplaza todo atributo que empieza por `%` con el valor de esa clave en el bundle recibido. Ejemplo real con `DialogoNuevaConexion.fxml`:

Antes:

```xml
<Label text="Nombre:" GridPane.rowIndex="0" GridPane.columnIndex="0"/>
<Label text="Password:"/>
<CheckBox fx:id="checkBoxSSL" text="Usar SSL"/>
<Button fx:id="botonProbar" text="Probar conexión"/>
<Button fx:id="botonGuardar" text="Guardar"/>
<Button fx:id="botonCancelar" text="Cancelar"/>
```

Después:

```xml
<Label text="%conexion.etiqueta.nombre" GridPane.rowIndex="0" GridPane.columnIndex="0"/>
<Label text="%conexion.etiqueta.contrasena"/>
<CheckBox fx:id="checkBoxSSL" text="%conexion.etiqueta.ssl"/>
<Button fx:id="botonProbar" text="%conexion.boton.probar"/>
<Button fx:id="botonGuardar" text="%comun.boton.guardar"/>
<Button fx:id="botonCancelar" text="%comun.boton.cancelar"/>
```

Otro ejemplo (`PanelArbolConexiones.fxml`), donde los botones son íconos y el texto traducible va en un tooltip y en el texto accesible:

```xml
<Button fx:id="btnNuevaConexion" text="+" accessibleText="%arbol.boton.nueva">
    <tooltip><Tooltip text="%arbol.boton.nueva"/></tooltip>
</Button>
<TextField fx:id="txtBusqueda" promptText="%arbol.busqueda.placeholder"/>
```

Reglas de FXML:

- Se traducen `text`, `promptText`, `title`, `accessibleText` y el `text` de `Tooltip`.
- No se traducen los valores que el controlador sobrescribe al iniciar (por ejemplo `text="0"` en `PanelEstadisticas.fxml` o `text=""` en `BarraEstado.fxml`).
- Un texto literal que empiece con `%` debe escaparse como `\%` (o moverse al controlador).
- Los íconos (`+`, `↺`, `−`) no se traducen.

### 2.4. Textos desde controladores y `MessageFormat`

Los textos armados en Java usan `Idioma.texto(...)` con las claves parametrizadas del catálogo.

Antes (`PanelResultadoQueryController`):

```java
labelEstado.setText(todasLasFilas.size() + " filas (" + resultado.getTiempoMs() + " ms)");
labelPagina.setText("Página " + (paginaActual + 1) + " de " + totalPaginas());
MenuItem itemCsv = new MenuItem("Exportar a CSV...");
```

Después:

```java
labelEstado.setText(Idioma.texto("resultado.estado.filas", todasLasFilas.size(), resultado.getTiempoMs()));
labelPagina.setText(Idioma.texto("resultado.paginacion.pagina", paginaActual + 1, totalPaginas()));
MenuItem itemCsv = new MenuItem(Idioma.texto("exportar.menu.csv"));
```

Reglas para mensajes parametrizados (ya están en el encabezado de `messages_es.properties` y se mantienen):

| Caso | Regla | Ejemplo |
| --- | --- | --- |
| Cantidades | Se pasan como número: `MessageFormat` aplica el separador del idioma (`1.234` en `es`, `1,234` en `en`). | `resultado.estado.filas={0} filas ({1} ms)` |
| Códigos | SQLState, código de error, puerto o versión se pasan como `String` para que no reciban separador de miles. | `Idioma.texto("error.sql.detalle", msg, sqlState, String.valueOf(codigo))` |
| Comilla simple | `MessageFormat` la usa como escape: hay que duplicarla (`''`). En español se evita usando «comillas angulares». En inglés, `Can''t connect: {0}`. | `conexion.estado.fallida=Could not connect: {0}` |
| Textos sin argumentos | No pasan por `MessageFormat`, así que `'` se escribe una sola vez. | `ventana.menu.archivo.salir=Exit` |
| Plurales | Para el MVP se acepta la forma neutra (`{0} filas`). Si se necesita distinguir, usar `ChoiceFormat`: `{0,choice,0#sin filas|1#1 fila|1<{0,number,integer} filas}`. | — |
| Orden de palabras | Siempre `{0}`, `{1}` en el catálogo; nunca concatenar fragmentos traducidos en Java, porque el orden cambia entre idiomas. | — |

## 3. Convención de claves

Formato: `<prefijo>.<tipo>.<nombre>` en minúsculas, separado por puntos, sin tildes ni espacios. Es la convención que ya usa `messages_es.properties`.

### 3.1. Prefijo por vista o panel

| Vista / clase | Prefijo | Ejemplos existentes |
| --- | --- | --- |
| Compartido entre vistas | `comun.` | `comun.boton.guardar`, `comun.boton.cancelar` |
| Errores compartidos | `error.` | `error.titulo`, `error.sql.detalle` |
| `VentanaPrincipal.fxml` | `ventana.` | `ventana.menu.archivo`, `ventana.acercade.contenido` |
| `DialogoNuevaConexion.fxml` | `conexion.` | `conexion.etiqueta.host`, `conexion.validacion.puerto.rango` |
| `PanelArbolConexiones.fxml` | `arbol.` | `arbol.busqueda.placeholder`, `arbol.nodo.cargando` |
| `PanelInfoTabla.fxml` | `tabla.` | `tabla.columna.tipo`, `tabla.titulo` |
| `PanelEditorSQL.fxml` | `editor.` | `editor.boton.ejecutar`, `editor.placeholder` |
| `DialogoConfirmacionDML` | `dml.` | `dml.peligro.cabecera` |
| `PanelResultadoQuery.fxml` | `resultado.` | `resultado.paginacion.pagina` |
| Exportadores | `exportar.` | `exportar.menu.json` |
| Importadores | `importar.` | `importar.completada` |
| `PanelHistorial.fxml` | `historial.` | `historial.titulo` |
| `BarraEstado.fxml` | `estado.` | `estado.sinconexion` |
| `PanelEstadisticas.fxml` | `estadisticas.` | `estadisticas.tiempopromedio` |
| Preferencias (nuevo) | `preferencias.` | `preferencias.idioma`, `preferencias.reiniciar` |

### 3.2. Segundo nivel (tipo de texto)

`titulo`, `menu`, `etiqueta`, `boton`, `columna`, `placeholder`, `estado`, `validacion`, `error`, `nodo`, `paginacion`. Si un texto no encaja, se usa el nombre de la acción (`conexion.estado.probando`).

### 3.3. Reglas

1. Una clave nueva se agrega **en el mismo PR** a `messages.properties`, `messages_es.properties` y `messages_en.properties`.
2. Un texto usado en dos vistas va en `comun.*` y no se duplica.
3. Las claves no se renombran ni se reciclan: si cambia el significado, se crea una clave nueva y se borra la anterior.
4. La terminología la fija `docs/i18n/glosario-localizacion-bd.md` («consulta», no «query»; «contraseña», no «password»).
5. Los mensajes de log (`logger.debug(...)`) y de excepciones técnicas **no** se traducen: van al log, no a la interfaz.

## 4. Selección y cambio de idioma

### 4.1. Dónde se guarda

Archivo nuevo `preferencias.properties`, resuelto con `ConfiguracionApp.resolverArchivoEnHome("preferencias.properties")`, así respeta el modo portable igual que `conexiones.json`:

```properties
# ~/.chuspadb/preferencias.properties
idioma=en
```

### 4.2. Orden de resolución al arrancar

1. Argumento de línea de comandos `--idioma=en` (útil para probar: `mvn javafx:run -Djavafx.args="--idioma=en"`).
2. Clave `idioma` de `preferencias.properties`.
3. Idioma del sistema (`Locale.getDefault()`), **solo si** está en `Idioma.SOPORTADOS`.
4. Español (`es`).

Se aplica en `App.start(...)` **antes** del primer `FXMLLoader`:

```java
Idioma.establecer(PreferenciasApp.idiomaInicial(getParameters()));
```

### 4.3. Cambio desde la interfaz

Se agrega el menú **Sesión → Idioma** (o **Archivo → Preferencias** cuando exista) con un `RadioMenuItem` por idioma soportado. Al elegir uno:

1. Se guarda `idioma=<código>` en `preferencias.properties`.
2. Se muestra `preferencias.reiniciar` («El cambio de idioma se aplicará al reiniciar ChuspaDB»).

Para el MVP **no** se recarga la escena en caliente: recargar exige volver a construir los 5 paneles, reconectar los handlers de `App.conectarHandlers` y conservar la conexión abierta, el texto del editor y el resultado actual. Queda como mejora posterior.

## 5. Fallback y claves faltantes

| Situación | Comportamiento |
| --- | --- |
| Idioma pedido no soportado (`fr`) | `Idioma.establecer` cae a `es`. |
| Falta la clave en `messages_en.properties` | `ResourceBundle` la busca en el padre `messages.properties` (español). El usuario ve el texto en español, no un error. |
| Falta la clave en todos los archivos y se usa desde Java | `Idioma.texto` devuelve `!clave!` y la aplicación sigue. |
| Falta la clave en todos los archivos y se usa desde FXML (`%clave`) | `FXMLLoader.load()` lanza `LoadException` y la vista no abre. Por eso la prueba de §6 es obligatoria. |
| Sistema operativo en otro idioma | `getNoFallbackControl` evita que se use el `Locale` del sistema como cadena intermedia. |

`messages.properties` (base) es una copia de `messages_es.properties`. Mientras el proyecto tenga solo dos idiomas, se mantiene en sincronía a mano; la prueba de §6 lo verifica.

## 6. Pruebas que acompañan la migración

Prueba unitaria nueva (`src/test/java/edu/sisinf/estante/config/CatalogoMensajesTest.java`, en el PR de la fase 0):

1. Las claves de `messages.properties`, `messages_es.properties` y `messages_en.properties` son exactamente las mismas.
2. Cada patrón se puede construir con `new MessageFormat(valor)` sin excepción.
3. Cada `%clave` encontrada en `src/main/resources/fxml/*.fxml` (expresión `="%([a-z0-9.]+)"`) existe en el catálogo.
4. Los marcadores `{n}` de una clave coinciden entre `es` y `en`.

Verificación manual por vista: arrancar con `--idioma=es` y con `--idioma=en`, abrir la vista migrada y comprobar que no aparece ningún `%clave` ni `!clave!`, y que ningún texto queda cortado (el inglés suele ser más corto, pero «Base de datos:» → «Database:» cambia el ancho de las etiquetas).

## 7. Plan incremental por archivo FXML

Cada fase es un PR independiente contra `dev`. La aplicación funciona igual al final de cada una.

| Fase | Archivos | Cambio | Riesgo |
| --- | --- | --- | --- |
| 0 | `config/Idioma.java` (nuevo), `App.java`, `i18n/messages.properties` (nuevo), `CatalogoMensajesTest.java` | Crear `Idioma`, pasar `Idioma.bundle()` a los 7 `FXMLLoader` y a `stage.setTitle`. Ningún FXML cambia todavía, así que no hay cambios visibles. | Bajo |
| 1 | `BarraEstado.fxml`, `BarraEstadoController.java` | `text="Sin conexión"` → `%estado.sinconexion`; `setText("Filas: " + n)` → `estado.filas`. | Bajo (16 líneas) |
| 2 | `PanelEditorSQL.fxml`, `PanelEditorSQLController.java` | Botones Ejecutar/Limpiar, placeholder y «Sin conexión» → `editor.*`, `comun.boton.limpiar`. | Bajo |
| 3 | `PanelEstadisticas.fxml` | 5 etiquetas → `estadisticas.*` (corrige «queries» → «consultas»). Los `text="0"` quedan igual. | Bajo |
| 4 | `PanelArbolConexiones.fxml`, `PanelArbolConexionesController.java` | `promptText` y nodos `(cargando...)`, `(Error SQL: …)` → `arbol.*`; agrega tooltips a `+ ↺ −` con claves nuevas `arbol.boton.nueva`, `arbol.boton.refrescar`, `arbol.boton.eliminar`. | Medio (textos dinámicos) |
| 5 | `PanelResultadoQuery.fxml`, `PanelResultadoQueryController.java` | «Listo», «Exportar CSV...», menú de exportación, paginación y estados → `resultado.*`, `exportar.*`. | Medio (10 textos en Java) |
| 6 | `DialogoNuevaConexion.fxml`, `DialogoNuevaConexionController.java` | Etiquetas, botones, validaciones y estados de prueba → `conexion.*`, `comun.*`. Agrega `conexion.etiqueta.ssl`. | Medio (validaciones) |
| 7 | `DialogoConfirmacionDML.java`, `App.java` (diálogos `mostrarError`) | Títulos y cabeceras de alertas → `dml.*`, `error.*`. | Medio |
| 8 | `VentanaPrincipal.fxml`, `VentanaPrincipalController.java` | Menús y diálogo «Acerca de» → `ventana.*`; agrega menú de idioma (§4.3) y `preferencias.*`. | Medio |
| 9 | `PanelInfoTabla.fxml`, `PanelHistorial.fxml` y sus controladores | Columnas y estados → `tabla.*`, `historial.*`. Estas vistas aún no se cargan en la ventana principal: se migran cuando se integren, o antes si se prueba su carga con el loader de la fase 0. | Bajo |

Orden elegido: primero las vistas pequeñas y sin lógica (fases 1 a 3) para validar el mecanismo; después las que tienen textos dinámicos; al final la ventana principal, porque agrega el selector de idioma y solo tiene sentido cuando el resto ya está traducido.

Checklist de cada PR de migración:

- [ ] Ningún `text=`, `promptText=` ni `title=` visible del FXML migrado queda sin `%`, salvo íconos y valores que el controlador sobrescribe.
- [ ] Las claves nuevas están en los tres `.properties`.
- [ ] `CatalogoMensajesTest` pasa.
- [ ] Captura de la vista en `es` y en `en` adjunta al PR.

## 8. Fuera de alcance

- Idiomas con escritura de derecha a izquierda (requiere `NodeOrientation`).
- Traducir los mensajes de error que devuelven los motores (MySQL, PostgreSQL, SQLite): se muestran tal como llegan.
- Traducir logs, documentación y nombres de clases.

## 9. Referencias

- [`ResourceBundle` (Java SE 17)](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/ResourceBundle.html)
- [`ResourceBundle.Control.getNoFallbackControl`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/ResourceBundle.Control.html#getNoFallbackControl(java.util.List))
- [`MessageFormat`](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/text/MessageFormat.html)
- [Introduction to FXML: Resource Resolution](https://openjfx.io/javadoc/21/javafx.fxml/javafx/fxml/doc-files/introduction_to_fxml.html#resource_resolution)
- `docs/i18n/glosario-localizacion-bd.md`
