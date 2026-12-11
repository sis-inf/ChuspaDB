# Suite de regresión manual: persistencia, modo portable y DML

> Planificación de pruebas manuales de regresión para las áreas más sensibles de ChuspaDB: guardado de conexiones, modo portable, historial, favoritos, protección DML y no exposición de contraseñas.

Esta suite se basa en el comportamiento real de la rama `dev`, revisado en estas clases:

- `dao/RepositorioConexionesJSON.java`
- `servicio/HistorialQuerys.java`
- `servicio/GestorFavoritos.java`
- `controller/DialogoConfirmacionDML.java`
- Además: `config/ConfiguracionApp.java`, `modelo/Conexion.java`, `App.java` y `src/main/resources/logback.xml`.

## 1. Objetivo y alcance

**Objetivo:** detectar regresiones en la persistencia de datos del usuario y en la protección contra sentencias destructivas antes de fusionar cambios en `dev`.

**Funcionalidades, rutas y pantallas cubiertas:**

| Área | Clase o pantalla | Archivo o ruta verificada |
| --- | --- | --- |
| Guardado de conexiones | Diálogo **Nueva conexión** (botón **+** o **Archivo → Nueva conexión...**), `RepositorioConexionesJSON` | `~/.chuspadb/conexiones.json` |
| Reconexión | Doble clic en una conexión del panel izquierdo | — |
| Modo portable | `ConfiguracionApp` | `<carpeta del .jar>/.chuspadb/` con `portable.flag` |
| Historial persistente | `HistorialQuerys` | `~/.chuspadb/historial.json` (límite de 50 entradas) |
| Favoritos | `GestorFavoritos` | `~/.chuspadb/favoritos.json` |
| Protección DML | `SqlValidator.esDestructiva` + `DialogoConfirmacionDML` | Diálogo **Confirmar ejecución** |
| Contraseñas | `Conexion.toString()` y logs | `~/.ChuspaDB/logs/chuspadb.log` |

**Notas sobre la implementación vigente en `dev`:**

- `HistorialQuerys` y `GestorFavoritos` **todavía no están conectados a la interfaz**: no existe panel de historial ni de favoritos. Por eso sus casos se ejecutan con `jshell` sobre las clases compiladas. Cuando exista la interfaz, estos casos deben actualizarse.
- El diálogo de confirmación aparece solo para sentencias que `SqlValidator.esDestructiva` marca como destructivas: `DELETE`, `DROP` y `UPDATE` sin `WHERE`. Un `UPDATE` con `WHERE` y un `INSERT` se ejecutan sin diálogo.
- El modo portable solo se activa al ejecutar un `.jar` con `portable.flag` en la misma carpeta. Con `mvn javafx:run` nunca se activa.
- Los logs se escriben en `~/.ChuspaDB/logs/`, incluso en modo portable. En Windows, `.chuspadb` y `.ChuspaDB` son la misma carpeta; en Linux son carpetas distintas.

**Fuera de alcance:**

- El botón **−** (eliminar conexión) del panel izquierdo: en `dev` no tiene ninguna acción asignada.
- El cifrado de contraseñas en `conexiones.json`: hoy se guardan en texto plano. El cambio está planificado en `docs/politica-cifrado-credenciales.md` y tendrá su propia suite.
- La exportación, el visor de resultados, el rendimiento y los tests automatizados de JUnit.

## 2. Entorno y precondiciones

**Herramientas:**

- **JDK 25 o superior.** El `pom.xml` usa JavaFX 27.0.1, que requiere JDK 25; con un JDK 17 la aplicación no arranca.
- Maven 3.8+ y Git. En Windows, usar Git Bash para los comandos de esta suite.
- SQLite: no requiere servidor; el archivo `.db` lo crea la propia aplicación.
- Docker con `docker compose`: **solo** para el caso DB-REG-16 (MySQL).

**Arranque:**

```bash
git checkout dev && git pull
mvn clean compile
mvn javafx:run
```

**Preparación para los casos con `jshell`** (DB-REG-07 a DB-REG-11 y DB-REG-15). En la raíz del proyecto:

```bash
mvn -q compile dependency:build-classpath -Dmdep.outputFile=cp.txt
# Windows (Git Bash):
jshell --class-path "target/classes;$(cat cp.txt)"
# Linux / macOS:
jshell --class-path "target/classes:$(cat cp.txt)"
```

Dentro de `jshell`, ejecutar al inicio de cada sesión:

```java
import edu.sisinf.chuspadb.servicio.*;
import edu.sisinf.chuspadb.modelo.*;
```

**Precondiciones generales:**

1. **Respaldar los datos reales** del ejecutor antes de empezar, y restaurarlos al terminar:
   ```bash
   cp -r ~/.chuspadb ~/.chuspadb-respaldo 2>/dev/null || true
   ```
   ```bash
   rm -rf ~/.chuspadb && mv ~/.chuspadb-respaldo ~/.chuspadb
   ```
2. Crear la carpeta de datos de prueba: `mkdir -p ~/chuspa-reg`.
3. Base de prueba `reg.db`: después de DB-REG-01, ejecutar en el editor SQL estas sentencias, una por una con `Ctrl + Enter`:
   ```sql
   CREATE TABLE items (id INTEGER PRIMARY KEY, nombre TEXT);
   ```
   ```sql
   INSERT INTO items (id, nombre) VALUES (1, 'alfa'), (2, 'beta'), (3, 'gama');
   ```
   Antes de cada caso DML, la tabla debe tener exactamente 3 filas (`SELECT COUNT(*) FROM items;` → `3`).
4. **Bloqueo conocido:** si al abrir **Nueva conexión** la aplicación lanza `NullPointerException ... "this.checkBoxSSL" is null`, el diálogo no se puede usar. En ese caso, los casos que lo necesitan (DB-REG-01 a DB-REG-06 y DB-REG-16) se registran como **Bloqueado** y se enlaza el issue del bug.
5. Registrar el SHA del commit probado: `git rev-parse --short HEAD`.

## 3. Casos de prueba

### DB-REG-01 — Ciclo completo: guardar conexión → reiniciar → reconectar

- **Tipo:** Válido
- **Escenario:** una conexión SQLite guardada sobrevive al cierre de la aplicación y permite reconectar.
- **Datos de entrada:** Nombre `reg-sqlite`; Motor `SQLite`; Base de datos `~/chuspa-reg/reg.db` escrito como ruta absoluta (en Windows, `C:\Users\<usuario>\chuspa-reg\reg.db`).
- **Pasos de ejecución:**
  1. Borrar el archivo de conexiones: `rm -f ~/.chuspadb/conexiones.json`.
  2. Ejecutar `mvn javafx:run`.
  3. Pulsar **+**, completar los datos de entrada y pulsar **Guardar**.
  4. Ejecutar `cat ~/.chuspadb/conexiones.json`.
  5. Cerrar ChuspaDB y volver a ejecutar `mvn javafx:run`.
  6. Hacer doble clic en `reg-sqlite` y ejecutar `SELECT 1;`.
- **Resultado esperado verificable:**
  - En el paso 4, el JSON es una lista con un objeto que tiene `"nombre" : "reg-sqlite"`, `"tipoMotor" : "SQLITE"`, la ruta en `basedatos` y un `id` con formato UUID.
  - En el paso 5, `reg-sqlite` aparece en el panel izquierdo.
  - En el paso 6, la consulta devuelve `1 filas`, sin errores.

### DB-REG-02 — Dos conexiones con el mismo nombre

- **Tipo:** Borde
- **Escenario:** `RepositorioConexionesJSON.guardar` no valida nombres duplicados; ambas conexiones deben conservarse con `id` distinto.
- **Datos de entrada:** dos conexiones con Nombre `duplicada`, Motor `SQLite`, Base de datos `~/chuspa-reg/dup.db`.
- **Pasos de ejecución:**
  1. Con la aplicación abierta, crear y guardar la primera conexión `duplicada`.
  2. Crear y guardar la segunda con los mismos datos.
  3. Reiniciar la aplicación.
  4. Ejecutar `grep -c '"nombre" : "duplicada"' ~/.chuspadb/conexiones.json`.
- **Resultado esperado verificable:**
  - El panel izquierdo muestra dos entradas `duplicada`.
  - El `grep` del paso 4 devuelve `2`.
  - Los dos objetos del JSON tienen valores de `id` diferentes.
  - `reg-sqlite` sigue presente.

### DB-REG-03 — Guardar conexión SQLite sin archivo

- **Tipo:** Inválido
- **Escenario:** la validación del formulario impide guardar una conexión incompleta.
- **Datos de entrada:** Nombre `sin-archivo`; Motor `SQLite`; Base de datos vacía.
- **Pasos de ejecución:**
  1. Ejecutar `sha256sum ~/.chuspadb/conexiones.json` y anotar el valor.
  2. Abrir **Nueva conexión**, completar los datos de entrada y pulsar **Guardar**.
  3. Cerrar el diálogo con **Cancelar** y repetir `sha256sum`.
- **Resultado esperado verificable:**
  - El diálogo muestra `El archivo de SQLite es obligatorio.`.
  - `sin-archivo` no aparece en el panel izquierdo.
  - El hash del paso 3 es idéntico al del paso 1.

### DB-REG-04 — Arranque con `conexiones.json` corrupto

- **Tipo:** Inválido
- **Escenario:** un archivo de conexiones dañado no debe sobrescribirse ni borrarse.
- **Datos de entrada:** contenido del archivo: `{esto no es json`
- **Pasos de ejecución:**
  1. Copiar el archivo actual: `cp ~/.chuspadb/conexiones.json ~/chuspa-reg/conexiones-ok.json`.
  2. Corromperlo: `printf '{esto no es json' > ~/.chuspadb/conexiones.json` y anotar `sha256sum ~/.chuspadb/conexiones.json`.
  3. Ejecutar `mvn javafx:run` y anotar lo que ocurre en la ventana y en la consola.
  4. Cerrar la aplicación (si abrió) y repetir `sha256sum`.
  5. Restaurar: `cp ~/chuspa-reg/conexiones-ok.json ~/.chuspadb/conexiones.json`.
- **Resultado esperado verificable:**
  - El hash del paso 4 es idéntico al del paso 2: el archivo no se modificó.
  - La aplicación informa un error de lectura comprensible (`Error al leer conexiones`), en un diálogo o en el log, sin borrar datos.
  - Si la aplicación se cierra sin ningún mensaje para el usuario, registrar **Falla** y adjuntar la salida de consola.

### DB-REG-05 — Modo portable: los datos se guardan junto al `.jar`

- **Tipo:** Válido
- **Escenario:** con `portable.flag` junto al `.jar`, las conexiones se guardan en `<carpeta del .jar>/.chuspadb/` y no en la carpeta del usuario.
- **Datos de entrada:** carpeta `~/chuspa-portable/`; archivo vacío `portable.flag`; conexión `portable-sqlite` → `~/chuspa-reg/portable.db`.
- **Pasos de ejecución:**
  1. Ejecutar `mvn -q package -DskipTests`.
  2. Preparar la carpeta portable:
     ```bash
     mkdir -p ~/chuspa-portable
     cp target/chuspadb-0.1.0-shaded.jar ~/chuspa-portable/
     touch ~/chuspa-portable/portable.flag
     ```
  3. Anotar `sha256sum ~/.chuspadb/conexiones.json`.
  4. Ejecutar `cd ~/chuspa-portable && java -jar chuspadb-0.1.0-shaded.jar`.
  5. Crear y guardar la conexión `portable-sqlite`, luego cerrar la aplicación.
  6. Ejecutar `cat ~/chuspa-portable/.chuspadb/conexiones.json` y repetir el `sha256sum` del paso 3.
- **Resultado esperado verificable:**
  - Al abrir en modo portable, el panel izquierdo **no** muestra `reg-sqlite`.
  - `~/chuspa-portable/.chuspadb/conexiones.json` existe y contiene solo `portable-sqlite`.
  - El hash de `~/.chuspadb/conexiones.json` no cambió.

### DB-REG-06 — `.jar` sin `portable.flag` vuelve al modo estándar

- **Tipo:** Borde
- **Escenario:** al quitar la bandera, la aplicación decide el modo de nuevo en cada inicio y usa la carpeta del usuario.
- **Datos de entrada:** la carpeta de DB-REG-05 sin el archivo `portable.flag`.
- **Pasos de ejecución:**
  1. Ejecutar `rm ~/chuspa-portable/portable.flag`.
  2. Ejecutar `cd ~/chuspa-portable && java -jar chuspadb-0.1.0-shaded.jar`.
  3. Observar el panel izquierdo y cerrar la aplicación.
- **Resultado esperado verificable:**
  - Aparecen `reg-sqlite` y las dos `duplicada`; `portable-sqlite` **no** aparece.
  - `~/chuspa-portable/.chuspadb/conexiones.json` sigue existiendo, sin cambios.

### DB-REG-07 — Historial persistente entre instancias

- **Tipo:** Válido
- **Escenario:** las entradas de historial se guardan en `historial.json` y se recuperan en una nueva instancia de `HistorialQuerys`.
- **Datos de entrada:** dos entradas:
  - `"SELECT * FROM items"`, base `"reg.db"`, `12` ms, exitosa.
  - `"SELECT * FROM itemz"`, base `"reg.db"`, `0` ms, fallida.
- **Pasos de ejecución:**
  1. Ejecutar `rm -f ~/.chuspadb/historial.json`.
  2. Abrir `jshell` (sección 2) y ejecutar:
     ```java
     var h = new HistorialQuerys();
     h.agregar("SELECT * FROM items", "reg.db", 12);
     h.agregar("SELECT * FROM itemz", "reg.db", 0, false);
     /exit
     ```
  3. Ejecutar `cat ~/.chuspadb/historial.json`.
  4. Abrir una **nueva** sesión de `jshell` y ejecutar:
     ```java
     var h2 = new HistorialQuerys();
     h2.obtenerTodos().size();
     h2.obtenerUltimo().query();
     h2.obtenerUltimo().exitosa();
     h2.obtenerSoloExitosas().size();
     ```
- **Resultado esperado verificable:**
  - En el paso 3 hay una lista JSON con 2 objetos, cada uno con `timestamp`, `query`, `baseDatos`, `duracionMs` y `exitosa`.
  - En el paso 4, `jshell` muestra en orden: `2`, `"SELECT * FROM itemz"`, `false`, `1`.

### DB-REG-08 — Límite de 50 entradas en el historial

- **Tipo:** Borde
- **Escenario:** al superar el límite, se descarta la entrada más antigua y el archivo nunca guarda más de 50.
- **Datos de entrada:** 51 consultas, de `"SELECT 1"` a `"SELECT 51"`.
- **Pasos de ejecución:**
  1. Ejecutar `rm -f ~/.chuspadb/historial.json`.
  2. En `jshell`:
     ```java
     var h = new HistorialQuerys();
     for (int i = 1; i <= 51; i++) h.agregar("SELECT " + i, "reg.db", i);
     /exit
     ```
  3. En una nueva sesión de `jshell`:
     ```java
     var h2 = new HistorialQuerys();
     h2.obtenerTodos().size();
     h2.obtenerTodos().get(0).query();
     h2.obtenerUltimo().query();
     ```
  4. Ejecutar `grep -o '"query"' ~/.chuspadb/historial.json | wc -l`.
- **Resultado esperado verificable:**
  - El paso 3 muestra `50`, `"SELECT 2"` y `"SELECT 51"`.
  - El paso 4 muestra `50`.

### DB-REG-09 — Historial con una entrada inválida

- **Tipo:** Inválido
- **Escenario:** `HistorialQuerys` rechaza un archivo con `duracionMs` negativa y no lo sobrescribe.
- **Datos de entrada:** contenido de `historial.json`:
  ```json
  [{"timestamp":1,"query":"SELECT 1","baseDatos":"reg.db","duracionMs":-5,"exitosa":true}]
  ```
- **Pasos de ejecución:**
  1. Escribir el contenido anterior en `~/.chuspadb/historial.json` y anotar `sha256sum ~/.chuspadb/historial.json`.
  2. En `jshell`, ejecutar `var h = new HistorialQuerys();`.
  3. Salir de `jshell` y repetir `sha256sum`.
- **Resultado esperado verificable:**
  - El paso 2 lanza `ErrorPersistencia` con el mensaje `El archivo de historial contiene una entrada inválida: ...historial.json`.
  - El hash del paso 3 es idéntico al del paso 1.

### DB-REG-10 — Favoritos intactos tras recargar

- **Tipo:** Válido
- **Escenario:** nombre, SQL, motor, fecha y categoría de los favoritos se conservan entre instancias de `GestorFavoritos`.
- **Datos de entrada:**
  - Favorito `"Ventas del mes"`, SQL `"SELECT * FROM items WHERE id > 1"`, motor `"SQLite"`, categoría `"Reportes"`.
  - Favorito `"Conteo"`, SQL `"SELECT COUNT(*) FROM items"`, motor `"SQLite"`, sin categoría.
- **Pasos de ejecución:**
  1. Ejecutar `rm -f ~/.chuspadb/favoritos.json`.
  2. En `jshell`:
     ```java
     var g = new GestorFavoritos();
     g.agregar(new FavoritoQuery("Ventas del mes", "SELECT * FROM items WHERE id > 1", "SQLite", null), "Reportes");
     g.agregar(new FavoritoQuery("Conteo", "SELECT COUNT(*) FROM items", "SQLite", null));
     /exit
     ```
  3. Ejecutar `cat ~/.chuspadb/favoritos.json` y anotar el valor de `fechaCreacion` de cada favorito.
  4. En una nueva sesión de `jshell`:
     ```java
     var g2 = new GestorFavoritos();
     g2.obtenerTodos().size();
     g2.buscar("ventas del mes").sql();
     g2.obtenerCategoria(g2.buscar("Ventas del mes"));
     g2.obtenerCategoria(g2.buscar("Conteo"));
     g2.buscar("Conteo").fechaCreacion();
     ```
- **Resultado esperado verificable:**
  - El paso 4 muestra, en orden: `2`, `"SELECT * FROM items WHERE id > 1"`, `"Reportes"` y `""`.
  - La fecha de `Conteo` coincide con la anotada en el paso 3.
  - La búsqueda no distingue mayúsculas de minúsculas.

### DB-REG-11 — Favorito con nombre duplicado

- **Tipo:** Inválido
- **Escenario:** no se permite un nombre repetido, aunque cambien las mayúsculas o los espacios, y el archivo no se altera.
- **Datos de entrada:** favorito `"  VENTAS DEL MES "`, SQL `"SELECT 1"`, motor `"SQLite"`. Precondición: DB-REG-10 ejecutado.
- **Pasos de ejecución:**
  1. Anotar `sha256sum ~/.chuspadb/favoritos.json`.
  2. En `jshell`:
     ```java
     var g = new GestorFavoritos();
     g.agregar(new FavoritoQuery("  VENTAS DEL MES ", "SELECT 1", "SQLite", null));
     g.obtenerTodos().size();
     ```
  3. Salir de `jshell` y repetir `sha256sum`.
- **Resultado esperado verificable:**
  - `agregar` lanza `IllegalArgumentException` con el mensaje `Ya existe una consulta guardada con el nombre: VENTAS DEL MES`.
  - `size()` devuelve `2`.
  - El hash no cambia.

### DB-REG-12 — Cancelar un `DELETE` sin `WHERE`

- **Tipo:** Válido
- **Escenario:** cancelar la confirmación no ejecuta nada en la base de datos.
- **Datos de entrada:** `DELETE FROM items;` sobre `reg.db` con 3 filas.
- **Pasos de ejecución:**
  1. Conectar a `reg-sqlite` y verificar que `SELECT COUNT(*) FROM items;` devuelve `3`.
  2. Anotar los valores del panel **Estadísticas de la sesión**.
  3. Ejecutar `DELETE FROM items;`.
  4. En el diálogo, pulsar **Cancelar**.
  5. Ejecutar de nuevo `SELECT COUNT(*) FROM items;`.
- **Resultado esperado verificable:**
  - En el paso 3 aparece un diálogo de error titulado **Confirmar ejecución**, con el encabezado `PELIGRO: DELETE sin WHERE afectará TODAS las filas de la tabla.` y los botones **Ejecutar sin WHERE** y **Cancelar**.
  - En el paso 5 el resultado sigue siendo `3`.
  - El total de queries de las estadísticas solo aumenta por los `SELECT`; el `DELETE` cancelado no se cuenta.

### DB-REG-13 — Cerrar con X el diálogo de un `DELETE` con `WHERE`

- **Tipo:** Borde
- **Escenario:** cerrar el diálogo con el botón **X** de la ventana o con `Esc` debe equivaler a cancelar.
- **Datos de entrada:** `DELETE FROM items WHERE id = 1;`
- **Pasos de ejecución:**
  1. Verificar que `SELECT COUNT(*) FROM items;` devuelve `3`.
  2. Ejecutar `DELETE FROM items WHERE id = 1;`.
  3. Cerrar el diálogo con la **X** de la ventana. Repetir el caso, en otro intento, cerrándolo con `Esc`.
  4. Ejecutar `SELECT * FROM items WHERE id = 1;`.
- **Resultado esperado verificable:**
  - En el paso 2 aparece un diálogo de advertencia con el encabezado `Esta consulta (DELETE) puede ser destructiva. ¿Continuar?`.
  - En el paso 4 la consulta devuelve `1 filas` (`1 | alfa`) en los dos intentos.
  - **Riesgo identificado:** este diálogo es de tipo `WARNING` y solo trae el botón **Aceptar**; en JavaFX, cerrar un diálogo con un único botón puede devolver ese botón. Si la fila se borra, registrar **Falla**, abrir un bug y restaurar la fila con `INSERT INTO items (id, nombre) VALUES (1, 'alfa');`.

### DB-REG-14 — `Enter` en el diálogo de `UPDATE` sin `WHERE`

- **Tipo:** Borde
- **Escenario:** en el diálogo de peligro, el botón por defecto es **Cancelar**, así que pulsar `Enter` sin pensar no modifica datos.
- **Datos de entrada:** `UPDATE items SET nombre = 'x';`
- **Pasos de ejecución:**
  1. Ejecutar `UPDATE items SET nombre = 'x';`.
  2. Cuando aparezca el diálogo, pulsar `Enter` sin usar el mouse.
  3. Ejecutar `SELECT nombre FROM items ORDER BY id;`.
- **Resultado esperado verificable:**
  - El diálogo muestra `PELIGRO: UPDATE sin WHERE afectará TODAS las filas de la tabla.`.
  - El paso 3 devuelve `alfa`, `beta` y `gama`; ninguna fila vale `x`.

### DB-REG-15 — `Conexion.toString()` no expone la contraseña

- **Tipo:** Válido
- **Escenario:** la representación de texto de una conexión, usada en logs, omite la contraseña.
- **Datos de entrada:** host `127.0.0.1`, puerto `3307`, base `chuspadb_test`, usuario `chuspa`, contraseña `Cl4ve-REG-2026!`.
- **Pasos de ejecución:**
  1. En `jshell`:
     ```java
     var c = new Conexion("reg-mysql", "127.0.0.1", 3307, "chuspadb_test", "chuspa", "Cl4ve-REG-2026!");
     c.toString();
     c.toString().contains("Cl4ve-REG-2026!");
     c.copiar("reg-mysql-copia").toString().contains("Cl4ve-REG-2026!");
     ```
- **Resultado esperado verificable:**
  - `toString()` muestra `id`, `nombre`, `host`, `puerto`, `basedatos`, `usuario`, `tipoMotor` y `usarSSL`, pero **no** la contraseña.
  - Las dos llamadas a `contains` devuelven `false`.

### DB-REG-16 — Logs sin contraseña tras un fallo de conexión MySQL

- **Tipo:** Inválido
- **Escenario:** un intento de conexión con contraseña incorrecta no deja la contraseña en los logs, en la consola ni en el mensaje de error. Requiere MySQL.
- **Datos de entrada:** conexión `reg-mysql`, motor `MySQL`, host `127.0.0.1`, puerto `3307`, base `chuspadb_test`, usuario `chuspa`, contraseña `Cl4ve-REG-2026!` (incorrecta; la real es `chuspa_lab`).
- **Pasos de ejecución:**
  1. Ejecutar `docker compose up -d mysql` y esperar a que `docker compose ps` muestre el servicio como `healthy`.
  2. Ejecutar `mvn javafx:run 2>&1 | tee ~/chuspa-reg/consola-db-reg-16.txt`.
  3. Crear la conexión con los datos de entrada, pulsar **Probar conexión** y luego **Guardar**.
  4. Hacer doble clic en `reg-mysql` y cerrar la aplicación.
  5. Ejecutar:
     ```bash
     grep -rn "Cl4ve-REG-2026" ~/.ChuspaDB/logs/ ~/chuspa-reg/consola-db-reg-16.txt
     ```
- **Resultado esperado verificable:**
  - Los pasos 3 y 4 muestran un error de autenticación (por ejemplo, `Access denied for user 'chuspa'`) sin la contraseña en el texto.
  - El `grep` del paso 5 **no devuelve ninguna línea** (código de salida `1`).
  - Que la contraseña aparezca en `conexiones.json` está fuera de alcance; ver la sección 1.

## 4. Plantilla de registro de resultados

Copiar esta tabla en `tests/reportes/ejecucion-regresion-persistencia-y-dml.md` y completarla durante la ejecución.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |
| DB-REG-01 | | | | |
| DB-REG-02 | | | | |
| DB-REG-03 | | | | |
| DB-REG-04 | | | | |
| DB-REG-05 | | | | |
| DB-REG-06 | | | | |
| DB-REG-07 | | | | |
| DB-REG-08 | | | | |
| DB-REG-09 | | | | |
| DB-REG-10 | | | | |
| DB-REG-11 | | | | |
| DB-REG-12 | | | | |
| DB-REG-13 | | | | |
| DB-REG-14 | | | | |
| DB-REG-15 | | | | |
| DB-REG-16 | | | | |
