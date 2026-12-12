# Checklist comparativo de pruebas multi-motor

> Suite manual para verificar que ChuspaDB se comporta de forma uniforme con SQLite, MySQL y PostgreSQL.

## 1. Objetivo y alcance

**Objetivo:** verificar que la misma secuencia funcional produce resultados equivalentes en los tres motores soportados, y detectar las diferencias que el usuario puede notar.

**Cubierto (en `dev`):**

| Área | Código base de referencia | Pantalla o ruta de uso |
| --- | --- | --- |
| Conexión | `dao/ConexionDAOSQLite.java`, `dao/ConexionDAOMySQL.java`, `dao/ConexionDAOPostgreSQL.java` | Diálogo «Nueva conexión» y lista de conexiones |
| Listado de esquemas y tablas, metadatos de columnas | `servicio/ExploradorEsquemas.java` | Explorador de esquemas (panel izquierdo) |
| `SELECT` | DAO de cada motor | Editor SQL y visor de resultados |
| `INSERT` / `UPDATE` / `DELETE` | DAO de cada motor | Editor SQL, diálogo de confirmación segura y visor de resultados |
| Generador `CREATE TABLE` | `servicio/ExploradorEsquemas.java` y DAO de cada motor | Opción de generar el `CREATE TABLE` de una tabla del explorador |
| Exportación | DAO de cada motor | Botón **Exportar CSV...** del visor (CSV, JSON y Excel) |

**Fuera de alcance:** otros motores distintos de SQLite, MySQL y PostgreSQL; SSL y autenticación avanzada; rendimiento y volumen de datos; historial de consultas y favoritos; apariencia de la interfaz; instalación y modo portable.

## 2. Entorno y precondiciones

**Herramientas:** JDK 25 (obligatorio: JavaFX 27 en `dev` no inicia con una versión anterior), Maven, cliente `sqlite3`, cliente `mysql` y cliente `psql`.

**Preparación del entorno de la aplicación (antes de ejecutar cualquier caso):**

1. Instalar JDK 25 y configurarlo como el JDK activo del equipo:
   - Linux o macOS: exportar `JAVA_HOME` con la ruta de instalación del JDK 25 y agregar `$JAVA_HOME/bin` al inicio del `PATH`.
   - Windows: definir la variable de entorno `JAVA_HOME` con la ruta del JDK 25 y poner `%JAVA_HOME%\bin` al inicio del `Path`.
2. Comprobar la versión de Java con `java -version`. La salida debe indicar la versión `25`. Si muestra otra versión, corregir `JAVA_HOME` y el `PATH` antes de continuar.
3. Comprobar que Maven usa ese mismo JDK con `mvn -version`. La línea `Java version` debe indicar `25` y su ruta debe apuntar al JDK 25 instalado.
4. Clonar el repositorio (o actualizarlo) y situarse en la rama `dev`:

   ```bash
   git clone https://github.com/sis-inf/ChuspaDB.git
   cd ChuspaDB
   git checkout dev
   git pull origin dev
   ```

5. Iniciar la aplicación desde la raíz del repositorio con `mvn javafx:run` y comprobar que se abre la ventana principal de ChuspaDB sin errores en la consola.
6. Anotar en el informe de ejecución la salida de `java -version` y el commit SHA de `dev` que se está probando.

Si la aplicación no inicia con el JDK 25, o si falla al abrir el diálogo «Nueva conexión», no se debe ejecutar el resto de los casos: marcarlos como `Bloqueado` y abrir un issue de tipo `bug`.

**Instancias:** SQLite local, una instancia MySQL y una instancia PostgreSQL accesibles desde el equipo de pruebas.

**Parámetros de conexión usados en todos los casos:**

| Motor | Parámetros |
| --- | --- |
| SQLite | Archivo `/tmp/chk-multimotor.db` (en Windows, `C:\temp\chk-multimotor.db`) |
| MySQL | Host `127.0.0.1`, puerto `3306`, base `chuspa_chk`, usuario `chk_user`, contraseña `chk_pass_123` |
| PostgreSQL | Host `127.0.0.1`, puerto `5432`, base `chuspa_chk`, usuario `chk_user`, contraseña `chk_pass_123`, esquema `public` |
| Base vacía | SQLite `/tmp/chk-vacia.db` (archivo nuevo); MySQL y PostgreSQL, base `chuspa_vacia` |

**Preparación (con clientes externos, antes de abrir ChuspaDB; así las estadísticas de la sesión no se alteran):**

1. MySQL: crear las bases `chuspa_chk` y `chuspa_vacia`, el usuario `chk_user` con contraseña `chk_pass_123` y todos los permisos sobre ambas bases.
2. PostgreSQL: crear el usuario `chk_user` con contraseña `chk_pass_123` y las bases `chuspa_chk` y `chuspa_vacia` con `chk_user` como dueño.
3. Crear en `chuspa_chk` (y en `/tmp/chk-multimotor.db` para SQLite) las tablas de prueba, con el DDL de cada motor:

   | Motor | DDL |
   | --- | --- |
   | SQLite | `CREATE TABLE chk_clientes (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, email TEXT, saldo REAL DEFAULT 0);` y `CREATE TABLE chk_sin_pk (dato TEXT);` |
   | MySQL | `CREATE TABLE chk_clientes (id INT PRIMARY KEY, nombre VARCHAR(100) NOT NULL, email VARCHAR(150), saldo DECIMAL(10,2) DEFAULT 0.00);` y `CREATE TABLE chk_sin_pk (dato VARCHAR(50));` |
   | PostgreSQL | `CREATE TABLE chk_clientes (id INTEGER PRIMARY KEY, nombre VARCHAR(100) NOT NULL, email VARCHAR(150), saldo NUMERIC(10,2) DEFAULT 0.00);` y `CREATE TABLE chk_sin_pk (dato VARCHAR(50));` |

4. En los tres motores, insertar los datos semilla:

   ```sql
   INSERT INTO chk_clientes (id, nombre, email, saldo) VALUES
     (1, 'Ana Rojas', 'ana@chk.test', 150.50),
     (2, 'Luis Pérez', NULL, 0.00),
     (3, 'María Ñandú', 'maria@chk.test', 999.99);
   INSERT INTO chk_sin_pk (dato) VALUES ('x');
   ```

5. Antes de cada ejecución completa, restaurar los datos semilla para que los casos no dependan del orden de ejecución anterior.

**Convención de ejecución:** cada caso se ejecuta **en los tres motores**. El estado del caso es `Pasa` solo si pasa en los tres; si falla en alguno, es `Falla` y se anota en cuál. Si una precondición impide ejecutarlo (por ejemplo, el diálogo «Nueva conexión» no abre), el estado es `Bloqueado`.

---

## 3. Casos de prueba

### DB-CHK-MOT-01

- **Tipo:** Válido
- **Escenario:** Abrir una conexión con parámetros correctos en cada motor.
- **Datos de entrada concretos:** los parámetros de conexión de la sección 2; consulta de comprobación `SELECT 1 AS ok;`
- **Pasos de ejecución:**
  1. Abrir ChuspaDB y el diálogo «Nueva conexión».
  2. Elegir el motor y completar los parámetros de la sección 2 para ese motor.
  3. Confirmar la conexión.
  4. En el editor SQL, ejecutar `SELECT 1 AS ok;` con `Ctrl` + `Enter`.
  5. Repetir los pasos 1 a 4 para cada uno de los tres motores.
- **Resultado esperado verificable:** en cada motor la conexión queda abierta y activa sin mensaje de error, y el visor muestra una columna `ok` con una fila de valor `1` y la línea de estado `1 filas (N ms)`.

### DB-CHK-MOT-02

- **Tipo:** Inválido
- **Escenario:** Intentar conectar con datos incorrectos; la aplicación debe informar el error y seguir usable.
- **Datos de entrada concretos:**
  - SQLite: archivo `/ruta/inexistente/chk.db` (la carpeta no existe).
  - MySQL: contraseña `clave_incorrecta`, resto igual a la sección 2.
  - PostgreSQL: puerto `5999`, resto igual a la sección 2.
- **Pasos de ejecución:**
  1. Abrir el diálogo «Nueva conexión» y elegir el motor.
  2. Completar los datos de entrada de ese motor.
  3. Confirmar la conexión.
  4. Anotar el mensaje mostrado.
  5. Abrir de nuevo el diálogo con los parámetros correctos de la sección 2 y confirmar.
- **Resultado esperado verificable:** en los tres motores aparece un mensaje de error (no una excepción sin controlar ni un cierre de la aplicación), la conexión inválida no queda en la lista de conexiones activas y el paso 5 conecta con normalidad.

### DB-CHK-MOT-03

- **Tipo:** Borde
- **Escenario:** Conectar con una base de datos sin ninguna tabla.
- **Datos de entrada concretos:** base vacía de la sección 2 (`/tmp/chk-vacia.db`, `chuspa_vacia`, `chuspa_vacia`).
- **Pasos de ejecución:**
  1. Abrir una conexión a la base vacía del motor.
  2. Expandir esa conexión en el explorador de esquemas.
  3. Ejecutar `SELECT 1 AS ok;`.
- **Resultado esperado verificable:** la conexión se abre sin error, el explorador muestra el esquema o la base sin ninguna tabla de usuario (sin mensaje de error) y el `SELECT 1 AS ok;` devuelve `1`.

### DB-CHK-MOT-04

- **Tipo:** Válido
- **Escenario:** Listar los esquemas y las tablas de la base de pruebas.
- **Datos de entrada concretos:** conexión a la base de pruebas de la sección 2, con las tablas `chk_clientes` y `chk_sin_pk`.
- **Pasos de ejecución:**
  1. Abrir la conexión de pruebas del motor.
  2. Expandir la conexión en el explorador de esquemas.
  3. Expandir el esquema o la base que contiene las tablas.
  4. Anotar el nombre del esquema y las tablas mostradas.
- **Resultado esperado verificable:** aparece el esquema `main` en SQLite, `chuspa_chk` en MySQL y `public` en PostgreSQL; dentro de él están las tablas `chk_clientes` y `chk_sin_pk`, sin ninguna otra tabla de usuario y sin mensaje de error.

### DB-CHK-MOT-05

- **Tipo:** Válido
- **Escenario:** Consultar los metadatos de las columnas de una tabla con clave primaria, valor por defecto y restricción `NOT NULL`.
- **Datos de entrada concretos:** tabla `chk_clientes` con las columnas `id`, `nombre`, `email` y `saldo`.
- **Pasos de ejecución:**
  1. En el explorador, seleccionar la tabla `chk_clientes`.
  2. Abrir la vista de columnas o metadatos de la tabla.
  3. Anotar, para cada columna, el nombre, el tipo, si admite `NULL` y si es clave primaria.
- **Resultado esperado verificable:** se muestran exactamente 4 columnas en el orden `id`, `nombre`, `email`, `saldo`; `id` figura como clave primaria; `nombre` como no nulo; `email` y `saldo` como nulos permitidos; y el tipo de cada columna coincide con el declarado: `INTEGER`/`TEXT`/`TEXT`/`REAL` en SQLite, `INT`/`VARCHAR(100)`/`VARCHAR(150)`/`DECIMAL(10,2)` en MySQL e `INTEGER`/`VARCHAR(100)`/`VARCHAR(150)`/`NUMERIC(10,2)` en PostgreSQL (se acepta una representación equivalente del mismo tipo, por ejemplo `int4` por `INTEGER`).

### DB-CHK-MOT-06

- **Tipo:** Borde
- **Escenario:** Consultar los metadatos de una tabla sin clave primaria.
- **Datos de entrada concretos:** tabla `chk_sin_pk` con una sola columna `dato`.
- **Pasos de ejecución:**
  1. En el explorador, seleccionar la tabla `chk_sin_pk`.
  2. Abrir la vista de columnas o metadatos.
- **Resultado esperado verificable:** se muestra 1 columna llamada `dato` de tipo texto (`TEXT` o `VARCHAR(50)`), sin marca de clave primaria y sin mensaje de error.

### DB-CHK-MOT-07

- **Tipo:** Válido
- **Escenario:** Ejecutar un `SELECT` con ordenamiento sobre datos con un valor `NULL` y caracteres con tilde.
- **Datos de entrada concretos:** `SELECT id, nombre, email FROM chk_clientes ORDER BY id;`
- **Pasos de ejecución:**
  1. Con la conexión de pruebas activa, escribir la consulta en el editor SQL.
  2. Ejecutarla con `Ctrl` + `Enter`.
  3. Revisar la tabla de resultados y la línea de estado.
- **Resultado esperado verificable:** el visor muestra 3 filas en orden `1 | Ana Rojas | ana@chk.test`, `2 | Luis Pérez | (vacío)`, `3 | María Ñandú | maria@chk.test`; la celda `email` de la fila 2 aparece en blanco por ser `NULL`; los acentos y la `Ñ` se ven bien; la línea de estado indica `3 filas (N ms)`.

### DB-CHK-MOT-08

- **Tipo:** Borde
- **Escenario:** Ejecutar un `SELECT` correcto que no devuelve ninguna fila.
- **Datos de entrada concretos:** `SELECT * FROM chk_clientes WHERE id = -1;`
- **Pasos de ejecución:**
  1. Escribir la consulta en el editor SQL.
  2. Ejecutarla con `Ctrl` + `Enter`.
- **Resultado esperado verificable:** el visor muestra los encabezados `id`, `nombre`, `email` y `saldo` sin ninguna fila, la línea de estado indica `0 filas (N ms)` y no aparece ningún mensaje de error.

### DB-CHK-MOT-09

- **Tipo:** Inválido
- **Escenario:** Consultar una tabla que no existe y comprobar que la conexión sigue usable.
- **Datos de entrada concretos:** `SELECT * FROM chk_no_existe;` y después `SELECT COUNT(*) AS n FROM chk_clientes;`
- **Pasos de ejecución:**
  1. Ejecutar `SELECT * FROM chk_no_existe;`.
  2. Anotar el mensaje de error de la línea de estado.
  3. Ejecutar `SELECT COUNT(*) AS n FROM chk_clientes;`.
- **Resultado esperado verificable:** el paso 1 muestra un mensaje de error que nombra la tabla inexistente, con la forma propia de cada motor (SQLite: `no such table: chk_no_existe`; MySQL: `Table 'chuspa_chk.chk_no_existe' doesn't exist`; PostgreSQL: `relation "chk_no_existe" does not exist`), la tabla de resultados queda vacía y la aplicación no se cierra; el paso 3 devuelve `n = 3`.

### DB-CHK-MOT-10

- **Tipo:** Válido
- **Escenario:** Ciclo completo `INSERT`, `UPDATE` y `DELETE` sobre un registro nuevo.
- **Datos de entrada concretos:**
  - `INSERT INTO chk_clientes (id, nombre, email, saldo) VALUES (4, 'Jorge Quispe', NULL, 10.00);`
  - `UPDATE chk_clientes SET saldo = 20.00 WHERE id = 4;`
  - `DELETE FROM chk_clientes WHERE id = 4;`
  - Verificación: `SELECT id, nombre, saldo FROM chk_clientes WHERE id = 4;`
- **Pasos de ejecución:**
  1. Ejecutar el `INSERT` y anotar la línea de estado.
  2. Ejecutar la verificación y anotar el saldo.
  3. Ejecutar el `UPDATE` y anotar la línea de estado.
  4. Ejecutar la verificación y anotar el saldo.
  5. Ejecutar el `DELETE`; si aparece el diálogo de confirmación, confirmar la operación.
  6. Ejecutar la verificación.
- **Resultado esperado verificable:** cada sentencia de escritura muestra `1 filas afectadas (N ms)`; la verificación del paso 2 devuelve `4 | Jorge Quispe | 10` (o `10.00`); la del paso 4 devuelve saldo `20` (o `20.00`); y la del paso 6 devuelve 0 filas.

### DB-CHK-MOT-11

- **Tipo:** Borde
- **Escenario:** Sentencias de escritura que no afectan ninguna fila y una operación cancelada en la confirmación.
- **Datos de entrada concretos:**
  - `UPDATE chk_clientes SET saldo = 1.00 WHERE id = -1;`
  - `DELETE FROM chk_clientes WHERE id = 3;` (cancelando la confirmación)
  - Verificación: `SELECT COUNT(*) AS n FROM chk_clientes;`
- **Pasos de ejecución:**
  1. Ejecutar el `UPDATE` con `id = -1` y anotar la línea de estado.
  2. Ejecutar el `DELETE` de la fila 3.
  3. En el diálogo de confirmación, elegir la opción de cancelar.
  4. Ejecutar la verificación.
- **Resultado esperado verificable:** el paso 1 indica `0 filas afectadas (N ms)` sin error; el paso 3 no ejecuta el borrado; y la verificación devuelve `n = 3`, de modo que la fila `María Ñandú` sigue existiendo.

### DB-CHK-MOT-12

- **Tipo:** Inválido
- **Escenario:** Sentencias de escritura que violan restricciones de la tabla.
- **Datos de entrada concretos:**
  - Clave duplicada: `INSERT INTO chk_clientes (id, nombre, email, saldo) VALUES (1, 'Duplicado', NULL, 0.00);`
  - Campo obligatorio nulo: `INSERT INTO chk_clientes (id, nombre, email, saldo) VALUES (9, NULL, NULL, 0.00);`
  - Verificación: `SELECT COUNT(*) AS n FROM chk_clientes;`
- **Pasos de ejecución:**
  1. Ejecutar el `INSERT` con clave duplicada y anotar el mensaje.
  2. Ejecutar el `INSERT` con `nombre` nulo y anotar el mensaje.
  3. Ejecutar la verificación.
- **Resultado esperado verificable:** cada `INSERT` muestra un mensaje de error de restricción, con la forma propia de cada motor (clave duplicada: SQLite `UNIQUE constraint failed: chk_clientes.id`, MySQL `Duplicate entry '1' for key`, PostgreSQL `duplicate key value violates unique constraint`; nombre nulo: SQLite `NOT NULL constraint failed: chk_clientes.nombre`, MySQL `Column 'nombre' cannot be null`, PostgreSQL `null value in column "nombre"` con `violates not-null constraint`); la aplicación sigue respondiendo; y la verificación devuelve `n = 3`.

### DB-CHK-MOT-13

- **Tipo:** Válido
- **Escenario:** Generar el `CREATE TABLE` de una tabla con clave primaria y reproducirla.
- **Datos de entrada concretos:** tabla `chk_clientes`; el script generado se ejecuta cambiando el nombre de la tabla a `chk_clientes_gen`.
- **Pasos de ejecución:**
  1. En el explorador, seleccionar `chk_clientes` y usar la opción de generar el `CREATE TABLE`.
  2. Copiar el script generado.
  3. Pegarlo en el editor SQL y reemplazar el nombre `chk_clientes` por `chk_clientes_gen`.
  4. Ejecutar el script.
  5. Ejecutar `SELECT COUNT(*) AS n FROM chk_clientes_gen;`.
  6. Consultar los metadatos de `chk_clientes_gen` como en DB-CHK-MOT-05.
  7. Limpiar: ejecutar `DROP TABLE chk_clientes_gen;` (y confirmar si se pide).
- **Resultado esperado verificable:** el script generado empieza con `CREATE TABLE`, incluye las columnas `id`, `nombre`, `email` y `saldo` con su tipo, la clave primaria sobre `id` y `NOT NULL` en `nombre`; el paso 4 se ejecuta sin error con sintaxis válida para ese motor; el paso 5 devuelve `n = 0`; y los metadatos del paso 6 coinciden con los de `chk_clientes`.

### DB-CHK-MOT-14

- **Tipo:** Borde
- **Escenario:** Generar el `CREATE TABLE` de una tabla sin clave primaria.
- **Datos de entrada concretos:** tabla `chk_sin_pk`.
- **Pasos de ejecución:**
  1. En el explorador, seleccionar `chk_sin_pk` y generar el `CREATE TABLE`.
  2. Revisar el script generado.
- **Resultado esperado verificable:** se genera un `CREATE TABLE` con una sola columna `dato` de tipo texto y sin cláusula `PRIMARY KEY`, sin mensaje de error y sin inventar una clave primaria.

### DB-CHK-MOT-15

- **Tipo:** Válido
- **Escenario:** Exportar un resultado de consulta a CSV.
- **Datos de entrada concretos:** consulta `SELECT id, nombre, email, saldo FROM chk_clientes ORDER BY id;`; archivo de salida `/tmp/chk-clientes.csv` (en Windows, `C:\temp\chk-clientes.csv`).
- **Pasos de ejecución:**
  1. Ejecutar la consulta.
  2. Pulsar **Exportar CSV...** y elegir **Exportar a CSV...**.
  3. Guardar el archivo con la ruta indicada.
  4. Abrir el archivo con un editor de texto.
- **Resultado esperado verificable:** el archivo tiene 4 líneas, la primera con los encabezados `id`, `nombre`, `email` y `saldo` en ese orden y las otras 3 con los datos de Ana Rojas, Luis Pérez y María Ñandú; el campo `email` de Luis Pérez queda vacío; el saldo de Ana Rojas equivale a `150.50` (se acepta `150.5`).

### DB-CHK-MOT-16

- **Tipo:** Borde
- **Escenario:** Exportar a JSON y a Excel un resultado con caracteres especiales.
- **Datos de entrada concretos:** consulta `SELECT nombre FROM chk_clientes WHERE id = 3;`; archivos `/tmp/chk-nombre.json` y `/tmp/chk-nombre.xlsx`.
- **Pasos de ejecución:**
  1. Ejecutar la consulta.
  2. Exportar a JSON con **Exportar a JSON...** y guardar el archivo.
  3. Exportar a Excel con **Exportar a Excel...** y guardar el archivo.
  4. Abrir el JSON con un editor de texto y el archivo de Excel con una hoja de cálculo.
- **Resultado esperado verificable:** ambos archivos se abren sin error y contienen un único valor `María Ñandú`, con la tilde y la `Ñ` correctas, sin caracteres corruptos.

### DB-CHK-MOT-17

- **Tipo:** Inválido
- **Escenario:** Intentar exportar cuando la última sentencia no devolvió un resultado de consulta.
- **Datos de entrada concretos:** `UPDATE chk_clientes SET saldo = saldo WHERE id = 1;`
- **Pasos de ejecución:**
  1. Ejecutar el `UPDATE`.
  2. Observar el estado del botón **Exportar CSV...**.
- **Resultado esperado verificable:** el botón **Exportar CSV...** aparece desactivado, no se puede abrir el menú de exportación y la línea de estado indica `1 filas afectadas (N ms)`.

---

## 4. Plantilla de registro de resultados

Copia esta tabla en el informe de ejecución. Escribe una fila por cada ID `DB-CHK-MOT-XX`. En **Resultado real**, anota el resultado de cada motor (por ejemplo, `SQLite: ...; MySQL: ...; PostgreSQL: ...`). El estado es `Pasa` solo si el caso pasa en los tres motores.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |
|  |  |  |  |  |
