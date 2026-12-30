# Suite manual de smoke test — ChuspaDB

Prueba rápida, previa a una sesión de pruebas extensa, para confirmar que ChuspaDB compila, abre su ventana
principal, se conecta a un archivo SQLite local, muestra la conexión en el árbol, ejecuta consultas y exporta
resultados a CSV. Basada en `pom.xml`, `src/main/java/edu/sisinf/estante/Launcher.java` y `App.java` de `dev`.

## Objetivo y alcance

**Cubre:**

- Compilación limpia con Maven (`mvn clean compile`).
- Arranque con `mvn javafx:run` (clase principal `edu.sisinf.chuspadb.Launcher`, que llama a `App.main`) y
  apertura de la ventana principal **ChuspaDB** sin excepciones.
- Alta de una conexión SQLite desde el menú **Archivo → Nueva conexión...** (diálogo **Nueva conexión**:
  botones **Probar conexión** y **Guardar**).
- Conexión por doble clic en el árbol de conexiones, esquema mostrado debajo de la conexión y tablas mostradas
  debajo del esquema (DB-SMK-13).
- Ejecución de `SELECT 1` y de un `SELECT` sobre una tabla con el botón **Ejecutar (Ctrl+Enter)** del editor SQL.
- Exportación básica a CSV con el botón **Exportar CSV...** → **Exportar a CSV...** del panel de resultados.
- Mensajes de error de los casos inválidos más comunes (consulta vacía, sin conexión, tabla inexistente,
  archivo SQLite obligatorio, ruta inaccesible).

**Queda fuera de esta suite:**

- Conexiones a MySQL y PostgreSQL (necesitan un servidor externo).
- Exportación a JSON y a Excel, historial de consultas, favoritos, panel de estadísticas y menú **Sesión**.
- Pruebas de rendimiento, seguridad y de datos voluminosos.

## Entorno y precondiciones

- JDK 17 o superior (`java -version`) y Maven 3.8 o superior (`mvn -version`).
- Clon del repositorio en la rama `dev` actualizada (`git checkout dev` y `git pull upstream dev`); anotar el
  commit probado con `git rev-parse --short HEAD`.
- Arranque de la aplicación con `mvn javafx:run` desde la raíz del repositorio.
- Cliente `sqlite3` instalado, solo para preparar el archivo de datos. Archivo SQLite local creado antes de
  empezar (no requiere ningún servidor):

  ```bash
  rm -f /tmp/smoke.db /tmp/smoke-clientes.csv /tmp/smoke-cancelado.csv
  sqlite3 /tmp/smoke.db "CREATE TABLE clientes (id INTEGER PRIMARY KEY, nombre TEXT); INSERT INTO clientes (nombre) VALUES ('Ana'), ('Luis');"
  ```

- La ruta `/ruta/inexistente/` no existe en la máquina (`ls /ruta/inexistente/` da error).
- **Orden de ejecución:** los casos se ejecutan uno tras otro en orden numérico, de DB-SMK-01 a DB-SMK-13,
  en una misma sesión de la aplicación abierta en DB-SMK-02. DB-SMK-06 a DB-SMK-13, salvo DB-SMK-09, usan la
  conexión `smoke-sqlite` creada en DB-SMK-03.
- **DB-SMK-09** es el único caso que reinicia la aplicación: se ejecuta después de DB-SMK-08, cerrando
  ChuspaDB y volviendo a abrirla con `mvn javafx:run`, y se prueba **antes** de hacer doble clic en ninguna
  conexión. A continuación, DB-SMK-10 vuelve a conectar `smoke-sqlite`, y DB-SMK-11, DB-SMK-12 y DB-SMK-13
  siguen sobre esa conexión.

## Casos de prueba

| ID | Tipo | Escenario | Datos de entrada concretos | Pasos de ejecución | Resultado esperado verificable |
|---|---|---|---|---|---|
| DB-SMK-01 | Válido | Compilación limpia del proyecto | Comando `mvn clean compile` en la raíz del repositorio, rama `dev` | 1. Abrir una terminal en la raíz del repositorio.<br>2. Ejecutar `mvn clean compile`.<br>3. Revisar el final de la salida. | La salida termina con `BUILD SUCCESS` y no contiene ninguna línea `[ERROR]`. |
| DB-SMK-02 | Válido | Apertura de la ventana principal sin excepciones | Comando `mvn javafx:run` | 1. Ejecutar `mvn javafx:run` en la raíz del repositorio.<br>2. Esperar a que se abra la ventana.<br>3. Revisar la ventana y la salida de la terminal. | Se abre una ventana con título `ChuspaDB`, menús `Archivo`, `Sesión` y `Ayuda`, y la barra de estado muestra `Sin conexión`. La terminal no muestra `Exception` ni `Error al iniciar ChuspaDB`. |
| DB-SMK-03 | Válido | Alta y prueba de una conexión SQLite | Nombre: `smoke-sqlite`; Motor: `SQLITE`; Base de datos: `/tmp/smoke.db` | 1. Menú **Archivo → Nueva conexión...**.<br>2. Escribir `smoke-sqlite` en **Nombre:** y dejar **Motor:** en `SQLITE`.<br>3. Escribir `/tmp/smoke.db` en **Base de datos:**.<br>4. Pulsar **Probar conexión**.<br>5. Pulsar **Guardar**. | En el paso 4 el diálogo muestra `✅ Conexión exitosa (N ms)`. En el paso 5 el diálogo se cierra y bajo el nodo `Conexiones` del árbol aparece una entrada cuyo texto contiene `smoke-sqlite`. `grep smoke-sqlite ~/.chuspadb/conexiones.json` devuelve al menos una línea. |
| DB-SMK-04 | Inválido | Guardar una conexión SQLite sin archivo | Nombre: `smoke-sin-archivo`; Motor: `SQLITE`; Base de datos: vacío | 1. Menú **Archivo → Nueva conexión...**.<br>2. Escribir `smoke-sin-archivo` en **Nombre:** y dejar **Base de datos:** vacío.<br>3. Pulsar **Guardar**.<br>4. Pulsar **Cancelar**. | En el paso 3 el diálogo sigue abierto y muestra `❌ El archivo de SQLite es obligatorio.`. Tras el paso 4, ninguna entrada del árbol contiene `smoke-sin-archivo`. |
| DB-SMK-05 | Inválido | Probar una conexión SQLite en una ruta inaccesible | Nombre: `smoke-ruta-mala`; Motor: `SQLITE`; Base de datos: `/ruta/inexistente/smoke.db` | 1. Menú **Archivo → Nueva conexión...**.<br>2. Completar **Nombre:** y **Base de datos:** con los datos de entrada.<br>3. Pulsar **Probar conexión**.<br>4. Pulsar **Cancelar**. | En el paso 3 el diálogo muestra un mensaje que empieza con `❌ No se pudo conectar:` y la aplicación sigue abierta. |
| DB-SMK-06 | Válido | Conexión desde el árbol y esquema visible | Conexión `smoke-sqlite` creada en DB-SMK-03 | 1. Hacer doble clic sobre la entrada del árbol que contiene `smoke-sqlite`.<br>2. Esperar a que desaparezca `(conectando...)`.<br>3. Revisar el árbol y la barra de estado. | Bajo esa entrada aparece el nodo `main` y no queda `(conectando...)`. La barra de estado muestra `smoke-sqlite` en lugar de `Sin conexión`. No aparece ningún diálogo `Error de conexión`. |
| DB-SMK-07 | Válido | Ejecución de `SELECT 1` y de un `SELECT` sobre la tabla | `SELECT 1` y luego `SELECT id, nombre FROM clientes ORDER BY id` | 1. Con `smoke-sqlite` conectada, escribir `SELECT 1` en el editor.<br>2. Pulsar **Ejecutar (Ctrl+Enter)**.<br>3. Reemplazar el texto por `SELECT id, nombre FROM clientes ORDER BY id`.<br>4. Pulsar `Ctrl+Enter`. | Paso 2: la tabla de resultados tiene una columna `1` con una fila de valor `1` y el panel muestra `1 filas (N ms)`. Paso 4: la tabla muestra las filas `1, Ana` y `2, Luis`, el panel muestra `2 filas (N ms)` y el botón **Exportar CSV...** queda habilitado. |
| DB-SMK-08 | Borde | Ejecutar con el editor vacío | Editor SQL sin texto | 1. Con `smoke-sqlite` conectada, pulsar **Limpiar** en el editor.<br>2. Pulsar **Ejecutar (Ctrl+Enter)**. | Aparece una alerta de error con título `Consulta inválida`, encabezado `La sentencia SQL está vacía` y texto `Ingrese una sentencia SQL válida antes de ejecutar.`. |
| DB-SMK-09 | Inválido | Ejecutar una consulta sin conexión activa | `SELECT 1`, recién reabierta la aplicación y sin doble clic en ninguna conexión | 1. Después de DB-SMK-08, cerrar ChuspaDB y volver a abrirla con `mvn javafx:run`.<br>2. Sin hacer doble clic en ninguna conexión, escribir `SELECT 1` en el editor.<br>3. Pulsar **Ejecutar (Ctrl+Enter)**. | Aparece una alerta de error con título `Sin conexión`, encabezado `No existe conexión activa` y texto `Abra una conexión primero`. |
| DB-SMK-10 | Inválido | Consulta sobre una tabla que no existe | `SELECT * FROM tabla_inexistente` | 1. Conectar `smoke-sqlite` con doble clic sobre su entrada del árbol.<br>2. Escribir `SELECT * FROM tabla_inexistente`.<br>3. Pulsar **Ejecutar (Ctrl+Enter)**. | El panel de resultados muestra un mensaje de error en lugar de `N filas (N ms)`, el botón **Exportar CSV...** queda deshabilitado y la barra de estado muestra un mensaje que contiene `no such table: tabla_inexistente`. La aplicación sigue abierta. |
| DB-SMK-11 | Válido | Exportación básica a CSV | Resultado de `SELECT id, nombre FROM clientes ORDER BY id`; archivo `/tmp/smoke-clientes.csv` | 1. Ejecutar la consulta de los datos de entrada.<br>2. Pulsar **Exportar CSV...** y elegir **Exportar a CSV...**.<br>3. Guardar como `/tmp/smoke-clientes.csv`.<br>4. En una terminal, ejecutar `cat /tmp/smoke-clientes.csv`. | No aparece ninguna alerta `Error exportando`. La salida del paso 4 es exactamente tres líneas: `id,nombre`, `1,Ana` y `2,Luis`. |
| DB-SMK-12 | Borde | Cancelar el diálogo de guardado al exportar | Archivo `/tmp/smoke-cancelado.csv` (no se llega a guardar) | 1. Con el resultado de DB-SMK-11 en pantalla, pulsar **Exportar CSV...** → **Exportar a CSV...**.<br>2. Escribir `/tmp/smoke-cancelado.csv` como nombre y pulsar **Cancelar**.<br>3. En una terminal, ejecutar `ls /tmp/smoke-cancelado.csv`. | El diálogo se cierra sin ninguna alerta de error y `ls` responde que el archivo no existe. |
| DB-SMK-13 | Válido | Visualización de tablas en el árbol | Conexión `smoke-sqlite` conectada en DB-SMK-10; tabla `clientes` creada en las precondiciones | 1. Con `smoke-sqlite` conectada, ubicar en el árbol el nodo `main` que cuelga de su entrada.<br>2. Expandir `main` haciendo clic en su flecha (o doble clic sobre `main`).<br>3. Revisar los nodos que aparecen debajo de `main`. | Debajo de `main` aparece el nodo `clientes`, la única tabla de `/tmp/smoke.db`. En `dev` (94d1d0f) se espera que este caso **falle**: `App.abrirConexion` solo agrega los esquemas como hijos de la conexión y `main` queda sin hijos. Registrarlo como `Falla` y abrir el bug correspondiente. |

## Plantilla de registro de resultados

Copiar en el informe de ejecución y completar una fila por caso.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-SMK-01 | | | | |
| DB-SMK-02 | | | | |
| DB-SMK-03 | | | | |
| DB-SMK-04 | | | | |
| DB-SMK-05 | | | | |
| DB-SMK-06 | | | | |
| DB-SMK-07 | | | | |
| DB-SMK-08 | | | | |
| DB-SMK-09 | | | | |
| DB-SMK-10 | | | | |
| DB-SMK-11 | | | | |
| DB-SMK-12 | | | | |
| DB-SMK-13 | | | | |
