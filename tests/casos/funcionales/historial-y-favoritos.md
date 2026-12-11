# Plan de pruebas manuales: historial de consultas y favoritos

## 1. Objetivo y alcance

**Objetivo:** verificar el ciclo de vida del historial de consultas y de las consultas favoritas de ChuspaDB: registro de consultas exitosas y fallidas, orden, filtrado, recarga al editor, alta/renombrado/baja de favoritos, rechazo de duplicados y persistencia tras cerrar y reabrir la aplicación.

**Componentes cubiertos (comportamiento vigente en `dev`, commit `3ebcf8a`):**

| Componente | Archivo | Comportamiento relevante |
| --- | --- | --- |
| Historial (servicio) | `servicio/HistorialQuerys.java` | Guarda hasta **50** entradas en `~/.chuspadb/historial.json` (escritura atómica con archivo temporal). Al llegar a 50 descarta la más antigua. Cada entrada: `timestamp`, `query` (recortada con `trim`), `baseDatos`, `duracionMs`, `exitosa`. `obtenerTodos()` devuelve de la más antigua a la más reciente. Filtros: `obtenerPorBaseDatos(nombre)` (sin distinguir mayúsculas) y `obtenerSoloExitosas()`. Rechaza consulta vacía, base vacía y duración negativa. |
| Panel de historial | `controller/PanelHistorialController.java`, `fxml/PanelHistorial.fxml` | `ListView` con formato `[fecha corta] consulta` (máx. 60 caracteres + `...`), placeholder `Sin historial`, doble clic → callback `onQuerySeleccionada(query)`, botón **Limpiar** (solo vacía la lista visual). |
| Favoritos (servicio) | `servicio/GestorFavoritos.java`, `modelo/FavoritoQuery.java` | Guarda en `~/.chuspadb/favoritos.json` (`nombre`, `sql`, `motor`, `fechaCreacion`, `categoria`). Nombre único sin distinguir mayúsculas ni espacios extremos. `agregar`, `eliminar` (si no existe, no hace nada), `buscar`, `obtenerTodos`, `obtenerPorCategoria`. **No existe un método para renombrar**: renombrar = eliminar + agregar. |

**Limitación conocida de `dev` que condiciona la ejecución:** ninguna clase de la aplicación crea `HistorialQuerys` ni `GestorFavoritos`, y `PanelHistorial.fxml` no se carga en la ventana principal (lo dice el Javadoc de `PanelHistorialController`). Por eso cada caso tiene dos rutas:

- **Ruta UI:** ejecutar en la interfaz (`mvn javafx:run`). Si el panel de historial o la opción de favoritos no aparecen en la ventana principal del commit probado, el caso se registra como **Bloqueado** citando esta limitación (no como Falla).
- **Ruta servicio:** ejecutar los comandos `jshell` indicados contra las clases compiladas de `dev`. Verifica la lógica y la persistencia **hoy**, sin depender de la integración. Cada invocación de `jshell` es una JVM nueva, así que dos invocaciones seguidas equivalen a cerrar y reabrir la aplicación respecto de los archivos JSON.

El estado final de un caso se registra por ruta (por ejemplo `UI: Bloqueado / Servicio: Pasa`).

**Fuera de alcance:**

- Estadísticas de la sesión (`PanelEstadisticas`).
- Historial en motores MySQL/PostgreSQL: el historial se guarda en un archivo local; el motor solo cambia el nombre de `baseDatos`.
- Modo portable (`portable.flag`): solo cambia la carpeta de `historial.json` y `favoritos.json`.
- Concurrencia entre dos instancias abiertas a la vez.

## 2. Entorno y precondiciones

- **JDK y Maven:** el issue pide JDK 17+ y Maven 3.8+. **Verificado en `dev` (`3ebcf8a`):** JavaFX 27.0.1 está compilado para Java 25 y con JDK 17 `mvn javafx:run` falla con `module not found: javafx.controls`. Para la **Ruta UI** usar JDK 25 o superior. La **Ruta servicio** compila solo clases sin JavaFX y funciona con JDK 17 (comprobado con 17.0.18). Registrar `java -version` y `mvn -version`.
- Código en la rama `dev` actualizada; arranque de la Ruta UI con `mvn javafx:run` desde la raíz del repositorio.
- Base SQLite local (sección 3); no se requiere servidor externo.
- **Estado limpio:** cerrar ChuspaDB y renombrar `~/.chuspadb/historial.json` y `~/.chuspadb/favoritos.json` si existen (por ejemplo a `*.bak`).

### 2.1. Preparar la Ruta servicio

Desde la raíz del repositorio (Linux/macOS; en Windows con Git Bash, ver la nota):

```bash
mvn -q dependency:resolve                  # descarga Jackson y SLF4J a ~/.m2 si faltan
SEP=":"                                     # Windows (Git Bash): SEP=";"
R="$HOME/.m2/repository"                    # Windows (Git Bash): R="$(cygpath -m ~/.m2/repository)"
CASA="$HOME/chuspadb-pruebas/hist-home"     # Windows (Git Bash): CASA="$(cygpath -m ~)/chuspadb-pruebas/hist-home"
J="$R/com/fasterxml/jackson/core"
CP="target/svc${SEP}$J/jackson-databind/2.22.2/jackson-databind-2.22.2.jar${SEP}$J/jackson-core/2.22.2/jackson-core-2.22.2.jar${SEP}$J/jackson-annotations/2.22/jackson-annotations-2.22.jar${SEP}$R/org/slf4j/slf4j-api/2.0.20/slf4j-api-2.0.20.jar"
S=src/main/java/edu/sisinf/estante
javac -nowarn -d target/svc -cp "$CP" \
  $S/servicio/HistorialQuerys.java $S/servicio/GestorFavoritos.java \
  $S/modelo/EntradaHistorial.java $S/modelo/FavoritoQuery.java \
  $S/config/ConfiguracionApp.java $S/core/Error*.java
jsh() { jshell -R-Duser.home="$CASA" --class-path "$CP" "$@"; }
```

- `-R-Duser.home=$CASA` hace que los archivos se escriban en `$CASA/.chuspadb/` y no toquen los datos reales del usuario.
- Cada caso de la Ruta servicio se guarda como `caso.jsh` y se ejecuta con `jsh caso.jsh`. Todo script empieza con estas dos líneas y termina con `/exit`:

  ```java
  import edu.sisinf.chuspadb.servicio.*;
  import edu.sisinf.chuspadb.modelo.*;
  ```

- Para empezar de cero: `rm -rf "$CASA"`.
- Los avisos `SLF4J: No SLF4J providers were found` (no hay Logback en el classpath) y las líneas `ADVERTENCIA`/`WARNING` de `java.util.logging` son esperados y no son fallos.

## 3. Insumos embebidos

Base `historial.db` para la Ruta UI:

```bash
mkdir -p ~/chuspadb-pruebas
sqlite3 ~/chuspadb-pruebas/historial.db <<'SQL'
CREATE TABLE productos (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, precio REAL NOT NULL);
INSERT INTO productos VALUES (1, 'Teclado', 120.0), (2, 'Mouse', 45.5), (3, 'Monitor', 980.0);
SQL
```

Conexión: **Archivo → Nueva conexión**, Nombre `Historial QA`, Motor `SQLITE`, Base de datos `<HOME>/chuspadb-pruebas/historial.db`, **Guardar**, y doble clic sobre `Historial QA`.

Consultas usadas:

| Alias | SQL | Resultado en el motor |
| --- | --- | --- |
| Q1 | `SELECT * FROM productos;` | Éxito (3 filas) |
| Q2 | `SELECT nombre FROM productos WHERE precio > 100;` | Éxito (2 filas) |
| Q-ERR | `SELEC * FROM productos;` | Error de sintaxis |
| Q3 | `SELECT COUNT(*) FROM productos;` | Éxito (1 fila) |
| Q-LARGA | `SELECT id, nombre, precio FROM productos WHERE nombre LIKE '%o%' ORDER BY precio DESC;` (89 caracteres) | Éxito |

## 4. Casos de prueba

### DB-HIST-01 — Registro automático de una consulta exitosa
- **Tipo:** Válido
- **Escenario:** una consulta que se ejecuta bien queda en el historial con `exitosa = true`.
- **Datos de entrada:** Q1 sobre `Historial QA`; duración simulada `12` ms en la Ruta servicio.
- **Pasos (UI):**
  1. Con el estado limpio, iniciar `mvn javafx:run` y abrir `Historial QA`.
  2. Ejecutar Q1.
  3. Buscar el panel **Historial de queries** en la ventana principal.
  4. Ejecutar `cat ~/.chuspadb/historial.json`.
- **Pasos (servicio):**
  1. `rm -rf "$CASA"`.
  2. Ejecutar con `jsh`:

     ```java
     var h = new HistorialQuerys();
     h.agregar("  SELECT * FROM productos;  ", "Historial QA", 12);
     System.out.println(h.obtenerUltimo());
     /exit
     ```

  3. `cat "$CASA/.chuspadb/historial.json"`.
- **Resultado esperado:** UI: el panel muestra una fila `[<fecha y hora corta>] SELECT * FROM productos;` y `historial.json` tiene 1 entrada; si el panel no existe en la ventana, **Bloqueado**. Servicio: imprime `EntradaHistorial[timestamp=<epoch ms>, query=SELECT * FROM productos;, baseDatos=Historial QA, duracionMs=12, exitosa=true]` (la consulta sin espacios al inicio ni al final) y el JSON es `[{"timestamp":<n>,"query":"SELECT * FROM productos;","baseDatos":"Historial QA","duracionMs":12,"exitosa":true}]`.

### DB-HIST-02 — Registro automático de una consulta fallida
- **Tipo:** Válido
- **Escenario:** una consulta con error también se registra, marcada como fallida.
- **Datos de entrada:** Q-ERR; duración `3` ms.
- **Pasos (UI):**
  1. Ejecutar Q-ERR sobre `Historial QA` y cerrar el mensaje de error.
  2. Revisar el panel de historial y `~/.chuspadb/historial.json`.
- **Pasos (servicio):** sin borrar `$CASA` (continúa de DB-HIST-01):

  ```java
  var h = new HistorialQuerys();
  h.agregar("SELEC * FROM productos;", "Historial QA", 3, false);
  h.obtenerTodos().forEach(System.out::println);
  System.out.println("exitosas=" + h.obtenerSoloExitosas().size());
  /exit
  ```

- **Resultado esperado:** UI: Q-ERR aparece en el historial y en el JSON con `"exitosa":false`; **Bloqueado** si no hay panel. Servicio: se imprimen 2 entradas (Q1 con `exitosa=true`, Q-ERR con `exitosa=false`) y `exitosas=1`.

### DB-HIST-03 — Orden cronológico de las entradas
- **Tipo:** Válido
- **Escenario:** el historial conserva el orden de ejecución, de la más antigua a la más reciente.
- **Datos de entrada:** Q1, Q2, Q3 en ese orden con 1 segundo de separación.
- **Pasos (UI):**
  1. Desde estado limpio, ejecutar Q1, esperar 1 s, Q2, esperar 1 s, Q3.
  2. Observar el orden de las filas del panel.
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var h = new HistorialQuerys();
  h.agregar("SELECT * FROM productos;", "Historial QA", 5);
  Thread.sleep(1000);
  h.agregar("SELECT nombre FROM productos WHERE precio > 100;", "Historial QA", 4);
  Thread.sleep(1000);
  h.agregar("SELECT COUNT(*) FROM productos;", "Historial QA", 2);
  var t = h.obtenerTodos();
  t.forEach(e -> System.out.println(e.timestamp() + " " + e.query()));
  System.out.println("ascendente=" + (t.get(0).timestamp() < t.get(1).timestamp() && t.get(1).timestamp() < t.get(2).timestamp()));
  /exit
  ```

- **Resultado esperado:** UI: Q1 arriba, Q3 abajo, con horas crecientes (el panel muestra el orden que entrega el servicio); **Bloqueado** si no hay panel. Servicio: Q1, Q2, Q3 en ese orden y `ascendente=true`.

### DB-HIST-04 — Límite de 50 entradas
- **Tipo:** Borde
- **Escenario:** al registrar la entrada 51, se descarta la más antigua.
- **Datos de entrada:** 51 consultas `SELECT 1;` … `SELECT 51;`.
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var h = new HistorialQuerys();
  for (int i = 1; i <= 51; i++) h.agregar("SELECT " + i + ";", "Historial QA", 1);
  var t = h.obtenerTodos();
  System.out.println(t.size() + " | primera=" + t.get(0).query() + " | ultima=" + t.get(49).query());
  /exit
  ```

  Después: `python3 -c "import json; print(len(json.load(open('$CASA/.chuspadb/historial.json'))))"`.
- **Resultado esperado:** imprime `50 | primera=SELECT 2; | ultima=SELECT 51;`; `python3` imprime `50`. (Ruta UI: no aplica, ejecutar 51 consultas a mano no aporta; registrar `N/A`.)

### DB-HIST-05 — Búsqueda y filtro del historial
- **Tipo:** Válido
- **Escenario:** filtrar por base de datos (sin distinguir mayúsculas) y por consultas exitosas.
- **Datos de entrada:** 2 entradas en `Historial QA` (una fallida) y 1 en `Ventas`; filtros `historial qa` y `Inexistente`.
- **Pasos (UI):**
  1. Buscar en el panel de historial un campo de búsqueda o filtro.
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var h = new HistorialQuerys();
  h.agregar("SELECT * FROM productos;", "Historial QA", 5);
  h.agregar("SELEC * FROM productos;", "Historial QA", 1, false);
  h.agregar("SELECT * FROM ventas;", "Ventas", 7);
  System.out.println("historial qa=" + h.obtenerPorBaseDatos("historial qa").size());
  System.out.println("  Ventas  =" + h.obtenerPorBaseDatos("  Ventas  ").size());
  System.out.println("Inexistente=" + h.obtenerPorBaseDatos("Inexistente").size());
  System.out.println("exitosas=" + h.obtenerSoloExitosas().size());
  /exit
  ```

- **Resultado esperado:** UI: `dev` no tiene campo de búsqueda en `PanelHistorial.fxml` (solo título, **Limpiar** y la lista) → **Bloqueado**, anotar que el filtro solo existe en el servicio. Servicio: `historial qa=2`, `  Ventas  =1`, `Inexistente=0`, `exitosas=2`.

### DB-HIST-06 — Recargar una consulta en el editor con doble clic
- **Tipo:** Válido
- **Escenario:** doble clic en una entrada del historial lleva la consulta completa al editor SQL.
- **Datos de entrada:** Q-LARGA (89 caracteres) ya ejecutada.
- **Pasos (UI):**
  1. Ejecutar Q-LARGA.
  2. Pulsar **Limpiar** del editor SQL para vaciarlo.
  3. En el panel de historial, verificar que la fila muestra los primeros 60 caracteres seguidos de `...`.
  4. Hacer doble clic sobre esa fila.
  5. Hacer **un solo** clic sobre otra fila.
- **Resultado esperado:** en el paso 4 el editor muestra Q-LARGA **completa** (89 caracteres, no la versión cortada); en el paso 5 el editor no cambia. **Bloqueado** si el panel no está en la ventana principal o si el doble clic no tiene conectado `setOnQuerySeleccionada` (en `dev` no hay integración que lo conecte). Ruta servicio: no aplica (`N/A`), es comportamiento de interfaz.

### DB-HIST-07 — Guardar una consulta como favorito
- **Tipo:** Válido
- **Escenario:** alta de un favorito con categoría y persistencia en `favoritos.json`.
- **Datos de entrada:** nombre `Productos caros`, SQL Q2, motor `SQLITE`, categoría `reportes`.
- **Pasos (UI):**
  1. Escribir Q2 en el editor.
  2. Buscar la acción **Guardar como favorito** (menú, botón o atajo).
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var g = new GestorFavoritos();
  g.agregar(new FavoritoQuery("Productos caros", "SELECT nombre FROM productos WHERE precio > 100;", "SQLITE", null), "reportes");
  System.out.println(g.buscar("productos caros"));
  System.out.println("categoria=" + g.obtenerCategoria(g.buscar("Productos caros")));
  /exit
  ```

  Después: `cat "$CASA/.chuspadb/favoritos.json"`.
- **Resultado esperado:** UI: **Bloqueado** si `dev` no ofrece la acción (no existe en ningún FXML ni controlador). Servicio: imprime `FavoritoQuery{nombre='Productos caros', motor='SQLITE', sql='SELECT nombre FROM productos WHERE precio > 100;', fechaCreacion=<fecha actual>}` (la búsqueda no distingue mayúsculas) y `categoria=reportes`; el JSON tiene sangría y los campos `nombre`, `sql`, `motor`, `fechaCreacion` (ISO-8601) y `categoria`.

### DB-HIST-08 — Renombrar un favorito
- **Tipo:** Válido
- **Escenario:** cambiar el nombre conservando SQL, motor y categoría.
- **Datos de entrada:** favorito `Productos caros` de DB-HIST-07; nuevo nombre `Productos > 100`.
- **Pasos (UI):** buscar la acción **Renombrar** sobre el favorito.
- **Pasos (servicio):** sin borrar `$CASA`. Como `GestorFavoritos` no tiene `renombrar`, se hace eliminar + agregar:

  ```java
  var g = new GestorFavoritos();
  var viejo = g.buscar("Productos caros");
  var cat = g.obtenerCategoria(viejo);
  g.eliminar("Productos caros");
  g.agregar(new FavoritoQuery("Productos > 100", viejo.sql(), viejo.motor(), viejo.fechaCreacion()), cat);
  System.out.println("viejo=" + g.buscar("Productos caros"));
  System.out.println("nuevo=" + g.buscar("Productos > 100") + " cat=" + g.obtenerCategoria(g.buscar("Productos > 100")));
  System.out.println("total=" + g.obtenerTodos().size());
  /exit
  ```

- **Resultado esperado:** UI: **Bloqueado** (no hay acción de renombrar). Servicio: `viejo=null`; `nuevo=` muestra el mismo SQL, motor `SQLITE` y la misma `fechaCreacion` que en DB-HIST-07, con `cat=reportes`; `total=1`. Registrar como observación que falta un `renombrar` atómico: si `agregar` fallara después de `eliminar`, el favorito se perdería.

### DB-HIST-09 — Eliminar un favorito (existente e inexistente)
- **Tipo:** Válido
- **Escenario:** baja de un favorito y baja de uno que no existe.
- **Datos de entrada:** `Productos > 100` (de DB-HIST-08); nombre inexistente `No existe`.
- **Pasos (UI):** buscar la acción **Eliminar favorito**.
- **Pasos (servicio):** sin borrar `$CASA`:

  ```java
  var g = new GestorFavoritos();
  g.eliminar("  PRODUCTOS > 100 ");
  System.out.println("total=" + g.obtenerTodos().size());
  g.eliminar("No existe");
  System.out.println("sin error");
  /exit
  ```

  Después: `cat "$CASA/.chuspadb/favoritos.json"`.
- **Resultado esperado:** UI: **Bloqueado** si no hay acción. Servicio: `total=0`; `sin error` (eliminar un nombre inexistente no lanza excepción); el archivo contiene `[ ]`.

### DB-HIST-10 — Favorito duplicado
- **Tipo:** Inválido
- **Escenario:** no se permiten dos favoritos con el mismo nombre, aunque difieran mayúsculas o espacios.
- **Datos de entrada:** `Clientes activos` y luego `  CLIENTES ACTIVOS ` con otro SQL.
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var g = new GestorFavoritos();
  g.agregar(new FavoritoQuery("Clientes activos", "SELECT * FROM productos;", "SQLITE", null), "reportes");
  try {
      g.agregar(new FavoritoQuery("  CLIENTES ACTIVOS ", "SELECT 1;", "SQLITE", null));
  } catch (IllegalArgumentException e) {
      System.out.println("DUP: " + e.getMessage());
  }
  System.out.println("total=" + g.obtenerTodos().size() + " sql=" + g.buscar("clientes activos").sql());
  /exit
  ```

- **Resultado esperado:** UI: **Bloqueado** si no hay acción de guardar favorito. Servicio: imprime `DUP: Ya existe una consulta guardada con el nombre: CLIENTES ACTIVOS` y `total=1 sql=SELECT * FROM productos;` (el original no se modificó y el archivo sigue con 1 elemento).

### DB-HIST-11 — Persistencia tras cerrar y reabrir ChuspaDB
- **Tipo:** Válido
- **Escenario:** historial y favoritos sobreviven al reinicio.
- **Datos de entrada:** 2 consultas en el historial y 1 favorito `Conteo`.
- **Pasos (UI):**
  1. Desde estado limpio, ejecutar Q1 y Q3.
  2. Guardar Q3 como favorito `Conteo` (si la acción existe).
  3. Cerrar ChuspaDB con **Archivo → Salir** y volver a ejecutar `mvn javafx:run`.
  4. Revisar el panel de historial y la lista de favoritos.
- **Pasos (servicio):** `rm -rf "$CASA"`. Primer script (`sesion1.jsh`):

  ```java
  var h = new HistorialQuerys();
  h.agregar("SELECT * FROM productos;", "Historial QA", 5);
  h.agregar("SELECT COUNT(*) FROM productos;", "Historial QA", 2);
  new GestorFavoritos().agregar(new FavoritoQuery("Conteo", "SELECT COUNT(*) FROM productos;", "SQLITE", null), "kpi");
  /exit
  ```

  Segundo script en una JVM nueva (`sesion2.jsh`):

  ```java
  var h = new HistorialQuerys();
  h.obtenerTodos().forEach(e -> System.out.println(e.query() + " " + e.exitosa()));
  var g = new GestorFavoritos();
  System.out.println(g.obtenerTodos().size() + " " + g.buscar("conteo").sql() + " " + g.obtenerCategoria(g.buscar("Conteo")));
  /exit
  ```

- **Resultado esperado:** UI: tras reabrir, el historial muestra Q1 y Q3 en ese orden y el favorito `Conteo` sigue disponible; **Bloqueado** si los paneles no existen. Servicio: `sesion2` imprime `SELECT * FROM productos; true`, `SELECT COUNT(*) FROM productos; true` y `1 SELECT COUNT(*) FROM productos; kpi`.

### DB-HIST-12 — Archivos JSON dañados al iniciar
- **Tipo:** Inválido
- **Escenario:** un `historial.json` o `favoritos.json` corrupto produce un error claro y no se sobrescribe en silencio.
- **Datos de entrada:**
  - `printf '{"no":"es una lista"}' > "$CASA/.chuspadb/historial.json"`
  - `printf '[{"nombre":"X","sql":"SELECT 1","motor":"SQLITE","fechaCreacion":"ayer"}]' > "$CASA/.chuspadb/favoritos.json"`
- **Pasos (servicio):**
  1. `rm -rf "$CASA" && mkdir -p "$CASA/.chuspadb"` y crear los dos archivos indicados.
  2. Ejecutar:

     ```java
     try { new HistorialQuerys(); } catch (RuntimeException e) { System.out.println("HIST: " + e.getClass().getSimpleName() + " - " + e.getMessage()); }
     try { new GestorFavoritos(); } catch (RuntimeException e) { System.out.println("FAV: " + e.getClass().getSimpleName() + " - " + e.getMessage()); }
     /exit
     ```

  3. Ejecutar `cat "$CASA/.chuspadb/historial.json" "$CASA/.chuspadb/favoritos.json"`.
- **Pasos (UI):** copiar los mismos archivos a `~/.chuspadb/` (con respaldo previo), iniciar ChuspaDB y observar si muestra un aviso; luego restaurar el respaldo.
- **Resultado esperado:** Servicio: `HIST: ErrorPersistencia - El archivo de historial no contiene una lista JSON válida: <ruta>` y `FAV: IllegalStateException - El elemento 0 del archivo de favoritos es inválido`; ambos archivos conservan su contenido original (no se borran ni se reemplazan). UI: **Bloqueado** si la app no carga estos archivos al iniciar; si los carga, debe mostrar un error legible y no cerrarse.

### DB-HIST-13 — Datos inválidos al registrar
- **Tipo:** Inválido
- **Escenario:** el servicio rechaza entradas vacías o con duración negativa sin tocar el archivo.
- **Datos de entrada:** consulta `"   "`, base `""`, duración `-1`, favorito con nombre `" "`.
- **Pasos (servicio):** `rm -rf "$CASA"` y:

  ```java
  var h = new HistorialQuerys();
  for (Runnable r : new Runnable[]{
          () -> h.agregar("   ", "Historial QA", 1),
          () -> h.agregar("SELECT 1;", "", 1),
          () -> h.agregar("SELECT 1;", "Historial QA", -1),
          () -> new FavoritoQuery(" ", "SELECT 1;", "SQLITE", null)}) {
      try { r.run(); } catch (IllegalArgumentException e) { System.out.println("OK: " + e.getMessage()); }
  }
  System.out.println("total=" + h.obtenerTodos().size());
  /exit
  ```

  Después: `ls "$CASA/.chuspadb/historial.json"`.
- **Resultado esperado:** 4 líneas `OK:` con los mensajes `La sentencia SQL (query) no puede ser nula ni estar vacía.`, `El nombre de la base de datos no puede ser nulo ni estar vacío.`, `La duración en milisegundos no puede ser negativa.` y `El nombre no puede estar vacío`; `total=0`; `ls` responde `No such file or directory` (el archivo no se creó). Antes de cada `OK:` aparece una línea `ADVERTENCIA`/`WARNING` de `java.util.logging`: es esperada. (Ruta UI: el editor no ejecuta consultas vacías; ejecutar una consulta solo con espacios y verificar que no aparece en el historial; **Bloqueado** si no hay panel.)

### DB-HIST-14 — Botón Limpiar del panel de historial
- **Tipo:** Borde
- **Escenario:** **Limpiar** vacía la lista visible; se verifica si también borra el archivo.
- **Datos de entrada:** 3 entradas en el historial (Q1, Q2, Q3).
- **Pasos (UI):**
  1. Con 3 entradas visibles, anotar el contenido de `~/.chuspadb/historial.json`.
  2. Pulsar **Limpiar** en el panel de historial.
  3. Volver a revisar `historial.json`.
  4. Cerrar y reabrir ChuspaDB.
- **Resultado esperado:** tras el paso 2 la lista muestra `Sin historial`. Según el código de `dev`, `limpiarHistorial()` solo vacía la lista visual y no llama a `HistorialQuerys.limpiar()`: el archivo conserva las 3 entradas y vuelven a aparecer al reabrir. Registrar el comportamiento real; si el equipo espera que **Limpiar** borre el archivo, abrir un issue `bug` o `feature`. **Bloqueado** si el panel no está en la ventana principal. Ruta servicio: `h.limpiar()` deja `historial.json` como `[]`.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-HIST-01 | | | | |
| DB-HIST-02 | | | | |
| DB-HIST-03 | | | | |
| DB-HIST-04 | | | | |
| DB-HIST-05 | | | | |
| DB-HIST-06 | | | | |
| DB-HIST-07 | | | | |
| DB-HIST-08 | | | | |
| DB-HIST-09 | | | | |
| DB-HIST-10 | | | | |
| DB-HIST-11 | | | | |
| DB-HIST-12 | | | | |
| DB-HIST-13 | | | | |
| DB-HIST-14 | | | | |
