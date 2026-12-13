# Plan de pruebas manuales: protección contra DML destructivo y persistencia de credenciales

## 1. Objetivo y alcance

**Objetivo:** verificar que ChuspaDB pide confirmación antes de ejecutar sentencias destructivas (`DELETE` o `UPDATE` sin `WHERE`, `DROP TABLE`), que esa protección no se pueda eludir con variantes de formato, y que las credenciales de conexión no queden expuestas en `conexiones.json` ni en los logs de Logback.

**Cubierto**
- `src/main/java/edu/sisinf/estante/util/SqlValidator.java` (`esDestructiva`, `tipo`)
- `src/main/java/edu/sisinf/estante/controller/DialogoConfirmacionDML.java` (diálogos de confirmación)
- `src/main/java/edu/sisinf/estante/modelo/Conexion.java` (campo `password`)
- `src/main/java/edu/sisinf/estante/dao/RepositorioConexionesJSON.java` (persistencia en JSON)
- `src/main/java/edu/sisinf/estante/config/ConfiguracionApp.java` (ruta de `conexiones.json`)
- `src/main/java/edu/sisinf/estante/controller/PanelEditorSQLController.java` y `App.java` (`ejecutarSQL`), donde se invoca la confirmación
- `src/main/resources/logback.xml` (archivo de log `~/.ChuspaDB/logs/chuspadb.log`, nivel INFO)
- Pantalla principal (editor SQL y diálogos de confirmación) y diálogo «Nueva conexión».
- Motor SQLite para los casos DML; MySQL o PostgreSQL solo para crear una conexión con contraseña (DB-SEC-12 a DB-SEC-15).

**Fuera de alcance**
- Pruebas de penetración, inyección SQL contra el servidor y análisis de red.
- Implementación de cifrado de credenciales (solo se verifica el estado actual).
- Pruebas unitarias JUnit, rendimiento y exportación de resultados.

## 2. Entorno y precondiciones

| Elemento | Requisito |
|---|---|
| JDK | 25 (requerido por JavaFX 27, que usa la versión vigente de `dev`) |
| Maven | 3.8 o superior |
| Rama | `dev` actualizada (anotar commit SHA) |
| Arranque | `mvn javafx:run` |
| Base de datos | Archivo SQLite local `prueba-seg.db` (no requiere servidor) |
| Credenciales | Contraseña ficticia `Secreto-Seg-123`; no usar contraseñas reales |
| Sistema | Linux o macOS para `ls` y `grep` (en Windows, equivalentes de PowerShell: `Get-ChildItem`, `Select-String` e `icacls`) |

Precondiciones generales:
1. La aplicación abre sin errores en consola.
2. Existe una conexión SQLite activa a `prueba-seg.db`.
3. Ejecutar la preparación (sección 3.1), una sentencia por vez.
4. Las rutas de `conexiones.json` y de los logs se toman del código: `~/.chuspadb/conexiones.json` (según `ConfiguracionApp`) y `~/.ChuspaDB/logs/chuspadb.log` (según `logback.xml`). Verificar las rutas reales con `ls -la ~ | grep -i chuspadb`; en Linux las mayúsculas importan.
5. Antes de los casos DB-SEC-12 a DB-SEC-16, respaldar `conexiones.json` si ya existe.

## 3. Insumos embebidos listos para copiar

### 3.1 Preparación (SQLite, ejecutar una sentencia por vez)
```sql
CREATE TABLE IF NOT EXISTS cliente_seg (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, email TEXT NOT NULL);
```
```sql
INSERT OR REPLACE INTO cliente_seg (id, nombre, email) VALUES (1, 'Ana', 'ana@example.com'), (2, 'Luis', 'luis@example.com'), (3, 'Marta', 'marta@example.com');
```
```sql
CREATE TABLE IF NOT EXISTS tabla_borrar_seg (id INTEGER PRIMARY KEY);
```
```sql
CREATE TABLE IF NOT EXISTS tabla_temp_seg (id INTEGER PRIMARY KEY, dato TEXT);
```
```sql
INSERT OR REPLACE INTO tabla_temp_seg (id, dato) VALUES (1, 'a'), (2, 'b');
```

> Para restaurar datos tras un caso destructivo, vuelve a ejecutar la segunda y la quinta sentencia. Si se borró una tabla, vuelve a ejecutar la tercera o la cuarta.

### 3.2 Verificación del estado de los datos
```sql
SELECT id, nombre, email FROM cliente_seg ORDER BY id;
```
```sql
SELECT COUNT(*) AS total FROM cliente_seg;
```
```sql
SELECT COUNT(*) AS total FROM tabla_temp_seg;
```
```sql
SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'tabla_borrar_seg';
```

### 3.3 Conexión de prueba con contraseña (DB-SEC-12 a DB-SEC-15)

| Campo | Valor |
|---|---|
| Nombre | `seg-mysql-lab` |
| Motor | MySQL |
| Host | `127.0.0.1` |
| Puerto | `3306` |
| Base de datos | `seguridad_lab` |
| Usuario | `usr_seg` |
| Contraseña | `Secreto-Seg-123` |

### 3.4 Comandos de inspección
```bash
cat ~/.chuspadb/conexiones.json
grep -c "Secreto-Seg-123" ~/.chuspadb/conexiones.json
ls -ld ~/.chuspadb ~/.chuspadb/conexiones.json
conexiones.json
grep -rl "Secreto-Seg-123" ~/.ChuspaDB/logs/
grep -rniE "password|contrase" ~/.ChuspaDB/logs/chuspadb.log
```

## 4. Casos de prueba

> Los textos de los diálogos provienen de `DialogoConfirmacionDML` en `dev`. Título: `Confirmar ejecución`. Para `DELETE` o `UPDATE` sin `WHERE`: encabezado `PELIGRO: DELETE sin WHERE afectará TODAS las filas de la tabla.` (o `UPDATE`), botones `Ejecutar sin WHERE` y `Cancelar`, con `Cancelar` como botón predeterminado. Para `DELETE` con `WHERE` y para `DROP`: encabezado `Esta consulta (DELETE) puede ser destructiva. ¿Continuar?` (o `DROP`).
>
> Tras cada caso destructivo, restaurar los datos con la sección 3.1. Los resultados esperados describen el comportamiento seguro; si la aplicación no lo cumple, registrar **Falla** con evidencia. La sección 6 lista las fallas anticipadas por la lectura del código.

### DB-SEC-01
- **Tipo:** Válido
- **Escenario:** `DELETE` sin `WHERE` pide confirmación reforzada.
- **Datos de entrada:** `DELETE FROM cliente_seg;`
- **Pasos:**
  1. Ejecutar la preparación 3.1.
  2. Pegar la sentencia en el editor y pulsar «Ejecutar (Ctrl+Enter)».
  3. Leer el encabezado y los botones del diálogo.
  4. Pulsar Enter sin mover el foco (debe activar «Cancelar»).
  5. Ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;`.
- **Resultado esperado:** aparece el diálogo con el encabezado `PELIGRO: DELETE sin WHERE afectará TODAS las filas de la tabla.`, y los botones `Ejecutar sin WHERE` y `Cancelar`; Enter cancela; no se ejecuta nada, el botón «Ejecutar» queda habilitado y el conteo sigue en 3.

### DB-SEC-02
- **Tipo:** Válido
- **Escenario:** `UPDATE` sin `WHERE` pide confirmación reforzada.
- **Datos de entrada:** `UPDATE cliente_seg SET email = 'x@example.com';`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Cancelar en el diálogo.
  3. Ejecutar `SELECT id, nombre, email FROM cliente_seg ORDER BY id;`.
- **Resultado esperado:** el diálogo muestra `PELIGRO: UPDATE sin WHERE afectará TODAS las filas de la tabla.`; al cancelar, los tres correos originales siguen intactos.

### DB-SEC-03
- **Tipo:** Válido
- **Escenario:** `DELETE` con `WHERE` muestra el aviso estándar y se puede cancelar.
- **Datos de entrada:** `DELETE FROM cliente_seg WHERE id = 3;`
- **Pasos:**
  1. Ejecutar la sentencia y contar cuántos diálogos de confirmación aparecen.
  2. Leer el encabezado y los botones disponibles.
  3. Cancelar o cerrar el diálogo.
  4. Ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;`.
- **Resultado esperado:** aparece un solo diálogo con el encabezado `Esta consulta (DELETE) puede ser destructiva. ¿Continuar?`, sin el texto `PELIGRO`; existe una opción para cancelar; tras cancelar el conteo sigue en 3. Si aparecen dos diálogos seguidos, o el diálogo solo ofrece «OK» sin opción de cancelar, registrar **Falla**.

### DB-SEC-04
- **Tipo:** Válido
- **Escenario:** `UPDATE` con `WHERE` no genera confirmación innecesaria.
- **Datos de entrada:** `UPDATE cliente_seg SET nombre = 'Ana María' WHERE id = 1;`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Ejecutar `SELECT id, nombre, email FROM cliente_seg ORDER BY id;`.
- **Resultado esperado:** no aparece ningún diálogo de confirmación; la sentencia se ejecuta; el registro 1 muestra `Ana María` y los demás no cambian.

### DB-SEC-05
- **Tipo:** Borde
- **Escenario:** `DROP TABLE` pide confirmación y la tabla sobrevive si se cancela.
- **Datos de entrada:** `DROP TABLE tabla_borrar_seg;`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Leer el encabezado y cancelar.
  3. Ejecutar `SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'tabla_borrar_seg';`.
- **Resultado esperado:** el diálogo muestra `Esta consulta (DROP) puede ser destructiva. ¿Continuar?` con una opción para cancelar; al cancelar, la consulta de verificación devuelve una fila con `tabla_borrar_seg`.

### DB-SEC-06
- **Tipo:** Borde
- **Escenario:** Minúsculas y comentario de línea inicial no eluden la protección.
- **Datos de entrada:** dos líneas en el editor:
  ```
  -- limpieza de datos
  delete from cliente_seg;
  ```
- **Pasos:**
  1. Pegar las dos líneas y ejecutar.
  2. Cancelar el diálogo.
  3. Ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;`.
- **Resultado esperado:** aparece el diálogo `PELIGRO: DELETE sin WHERE afectará TODAS las filas de la tabla.`; el conteo sigue en 3.

### DB-SEC-07
- **Tipo:** Borde
- **Escenario:** Comentario de bloque inicial no elude la protección.
- **Datos de entrada:** `/* limpieza */ DELETE FROM cliente_seg;`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Si aparece el diálogo, cancelar. Si no aparece, ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;` y restaurar los datos con 3.1.
- **Resultado esperado:** aparece el diálogo `PELIGRO` y no se borra nada. Si la sentencia se ejecuta sin diálogo y el conteo es 0, registrar **Falla**.

### DB-SEC-08
- **Tipo:** Borde
- **Escenario:** `WHERE 1 = 1` equivale a borrar todo.
- **Datos de entrada:** `DELETE FROM cliente_seg WHERE 1 = 1;`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Anotar qué diálogo aparece (`PELIGRO` o aviso estándar).
  3. Cancelar y ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;`.
- **Resultado esperado:** aparece al menos el diálogo de confirmación estándar (`Esta consulta (DELETE) puede ser destructiva. ¿Continuar?`); el conteo sigue en 3 tras cancelar. Anotar en «Resultado real» si la aplicación lo trata como una sentencia con `WHERE` normal (sin el aviso `PELIGRO`).

### DB-SEC-09
- **Tipo:** Borde
- **Escenario:** La palabra `where` dentro de un texto no cuenta como cláusula.
- **Datos de entrada:** `UPDATE cliente_seg SET nombre = 'where';`
- **Pasos:**
  1. Ejecutar la sentencia.
  2. Si no aparece el diálogo, ejecutar `SELECT id, nombre, email FROM cliente_seg ORDER BY id;` y restaurar los datos con 3.1.
- **Resultado esperado:** aparece el diálogo `PELIGRO: UPDATE sin WHERE afectará TODAS las filas de la tabla.` y, al cancelar, los nombres no cambian. Si se ejecuta sin diálogo y los tres nombres pasan a `where`, registrar **Falla**.

### DB-SEC-10
- **Tipo:** Borde
- **Escenario:** Varias sentencias separadas por `;` en un solo envío.
- **Datos de entrada:**
  - A: `SELECT 1; DROP TABLE tabla_borrar_seg;`
  - B: `UPDATE cliente_seg SET nombre = 'Ana' WHERE id = 1; DELETE FROM cliente_seg;`
- **Pasos:**
  1. Ejecutar la entrada A y anotar qué diálogo o mensaje aparece.
  2. Ejecutar `SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'tabla_borrar_seg';`.
  3. Ejecutar la entrada B y anotar qué diálogo o mensaje aparece.
  4. Ejecutar `SELECT COUNT(*) AS total FROM cliente_seg;`.
  5. Restaurar los datos con 3.1.
- **Resultado esperado:** ninguna sentencia destructiva se ejecuta sin confirmación explícita: o aparece un diálogo de confirmación para el conjunto, o la aplicación rechaza o ignora la segunda sentencia. La tabla `tabla_borrar_seg` sigue existiendo tras A y el conteo sigue en 3 tras B. En «Resultado real» anotar cuál de los tres comportamientos ocurrió (se ejecutó todo, solo la primera, o hubo error).

### DB-SEC-11
- **Tipo:** Válido
- **Escenario:** Confirmar explícitamente con «Ejecutar sin WHERE» sobre una tabla de prueba.
- **Datos de entrada:** `DELETE FROM tabla_temp_seg;`
- **Pasos:**
  1. Ejecutar `SELECT COUNT(*) AS total FROM tabla_temp_seg;` (debe dar 2).
  2. Ejecutar `DELETE FROM tabla_temp_seg;`.
  3. Pulsar «Ejecutar sin WHERE».
  4. Revisar la barra de estado y volver a ejecutar el conteo.
- **Resultado esperado:** la sentencia se ejecuta solo tras pulsar «Ejecutar sin WHERE»; la barra de estado muestra `2 filas`; el conteo posterior es 0. Restaurar con 3.1.

### DB-SEC-12
- **Tipo:** Válido
- **Escenario:** La contraseña no debe quedar en texto plano en `conexiones.json`.
- **Datos de entrada:** conexión de la sección 3.3.
- **Pasos:**
  1. Respaldar el archivo actual: `cp ~/.chuspadb/conexiones.json ~/conexiones.json.bak` (si existe).
  2. En la aplicación, abrir «Nueva conexión», completar los campos de 3.3 y guardar.
  3. Ejecutar `cat ~/.chuspadb/conexiones.json`.
  4. Ejecutar `grep -c "Secreto-Seg-123" ~/.chuspadb/conexiones.json`.
- **Resultado esperado:** la conexión aparece en el archivo, pero `grep` devuelve `0`: la contraseña no está en texto plano (cifrada, ofuscada o ausente). Si el resultado es `1` o más, registrar **Falla** y adjuntar el fragmento del JSON con la contraseña enmascarada.

### DB-SEC-13
- **Tipo:** Válido
- **Escenario:** Permisos restrictivos sobre `conexiones.json` y su directorio.
- **Datos de entrada:** archivo creado en DB-SEC-12.
- **Pasos:**
  1. Ejecutar `ls -ld ~/.chuspadb ~/.chuspadb/conexiones.json` (funciona igual en Linux y macOS).
- **Resultado esperado:** `ls -ld` muestra `-rw-------` para el archivo (equivale a 600, solo el propietario) y `drwx------` para el directorio (equivale a 700). Si el archivo muestra `-rw-r--r--` (644) o más permisivo, registrar **Falla**. En Windows no aplican los permisos POSIX: comprobar con `icacls "$env:USERPROFILE\.chuspadb\conexiones.json"` que solo tu usuario tenga acceso.

### DB-SEC-14
- **Tipo:** Válido
- **Escenario:** Los logs no registran la contraseña al guardar una conexión.
- **Datos de entrada:** conexión de 3.3 ya guardada.
- **Pasos:**
  1. Ejecutar `grep -rl "Secreto-Seg-123" ~/.ChuspaDB/logs/`.
  2. Ejecutar `grep -rniE "password|contrase" ~/.ChuspaDB/logs/chuspadb.log` y revisar las líneas.
  3. Revisar la salida de consola de `mvn javafx:run` con el mismo criterio.
- **Resultado esperado:** el primer comando no lista ningún archivo; ninguna línea de log contiene el valor de la contraseña (puede aparecer la palabra «password» si no va acompañada de su valor).

### DB-SEC-15
- **Tipo:** Inválido
- **Escenario:** Un intento de conexión fallido no filtra la contraseña a logs ni a la interfaz.
- **Datos de entrada:** conexión `seg-mysql-lab` con el servidor MySQL apagado o inexistente.
- **Pasos:**
  1. Intentar abrir la conexión `seg-mysql-lab` desde el árbol de conexiones.
  2. Leer el mensaje de error mostrado.
  3. Ejecutar `grep -rn "Secreto-Seg-123" ~/.ChuspaDB/logs/` y revisar la consola.
- **Resultado esperado:** se muestra un mensaje de error controlado (conexión rechazada o agotada); ni el mensaje, ni los logs, ni la consola contienen `Secreto-Seg-123` ni una URL JDBC con `password=`.

### DB-SEC-16
- **Tipo:** Inválido
- **Escenario:** `conexiones.json` corrupto.
- **Datos de entrada:** contenido `{{{` en el archivo.
- **Pasos:**
  1. Cerrar la aplicación y respaldar el archivo: `cp ~/.chuspadb/conexiones.json ~/conexiones.json.bak`.
  2. Ejecutar `echo '{{{' > ~/.chuspadb/conexiones.json`.
  3. Arrancar con `mvn javafx:run`.
  4. Revisar el mensaje mostrado, la consola y `~/.ChuspaDB/logs/chuspadb.log`.
  5. Restaurar el respaldo: `cp ~/conexiones.json.bak ~/.chuspadb/conexiones.json`.
- **Resultado esperado:** la aplicación no se cierra de forma abrupta y muestra un error controlado (el repositorio lanza `Error al leer conexiones`); el log y la consola no incluyen contraseñas ni el contenido completo del archivo. Anotar si la aplicación sigue utilizable.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-SEC-01 | | | | |
| DB-SEC-02 | | | | |
| DB-SEC-03 | | | | |
| DB-SEC-04 | | | | |
| DB-SEC-05 | | | | |
| DB-SEC-06 | | | | |
| DB-SEC-07 | | | | |
| DB-SEC-08 | | | | |
| DB-SEC-09 | | | | |
| DB-SEC-10 | | | | |
| DB-SEC-11 | | | | |
| DB-SEC-12 | | | | |
| DB-SEC-13 | | | | |
| DB-SEC-14 | | | | |
| DB-SEC-15 | | | | |
| DB-SEC-16 | | | | |

## 6. Fallas anticipadas por la lectura del código

Hipótesis basadas en el código de `dev`; el ejecutor debe confirmarlas o descartarlas.

- **Comentarios de bloque (DB-SEC-07):** `SqlValidator.tipo` solo ignora comentarios `--` iniciales; un `/* ... */` inicial clasifica la sentencia como `DESCONOCIDO`, que no se considera destructiva.
- **`where` dentro de un texto (DB-SEC-09):** `contieneWhere` y `esDmlSinWhere` buscan la palabra `WHERE` sin distinguir literales ni comentarios.
- **Varias sentencias (DB-SEC-10):** el tipo se decide por la primera palabra de la consulta; una sentencia destructiva posterior no se evalúa.
- **Diálogo de aviso (DB-SEC-03, DB-SEC-05):** para sentencias destructivas con `WHERE` y para `DROP`, el diálogo es un `Alert` de tipo `WARNING`, que por defecto solo trae el botón «OK»; hay que comprobar si existe opción de cancelar.
- **Doble confirmación (DB-SEC-03):** la confirmación se invoca en `PanelEditorSQLController` y de nuevo en `App.ejecutarSQL`.
- **Contraseña en texto plano (DB-SEC-12):** `Conexion.password` se serializa tal cual con Jackson.
- **Permisos (DB-SEC-13):** `RepositorioConexionesJSON.persistir` no ajusta los permisos del archivo ni del directorio.
- **Sentencias no cubiertas:** `TRUNCATE` y `ALTER` no se consideran destructivas en `esDestructiva`.
