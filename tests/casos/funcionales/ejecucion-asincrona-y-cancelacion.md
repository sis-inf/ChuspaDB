# Plan de pruebas manuales: ejecución asíncrona, cancelación y barra de estado

## 1. Objetivo y alcance

**Objetivo:** verificar que las consultas largas no congelan la interfaz JavaFX, que la barra de estado informa tiempo, filas y mensajes correctamente y que, tras un error o una cancelación, la aplicación queda lista para ejecutar otra consulta.

**Cubierto**
- `src/main/java/edu/sisinf/estante/servicio/EjecutorQueryAsync.java`
- `src/main/java/edu/sisinf/estante/core/QueryTimer.java` (en `dev` la interfaz no lo usa; el tiempo mostrado viene de `ResultadoQuery.getTiempoMs()`)
- `src/main/java/edu/sisinf/estante/controller/BarraEstadoController.java`
- `src/main/java/edu/sisinf/estante/App.java` (`ejecutarSQL`, `manejarResultadoQuery`, `manejarErrorQuery`)
- `src/main/java/edu/sisinf/estante/controller/PanelEditorSQLController.java` (spinner y botón «Ejecutar (Ctrl+Enter)»)
- Pantalla principal: editor SQL, spinner de ejecución, barra de estado (etiquetas de tiempo, filas y mensaje), árbol de conexiones y panel de resultados.
- Motor SQLite (todos los casos) y MySQL/PostgreSQL (solo DB-ASYNC-13).

**Fuera de alcance**
- Pruebas unitarias JUnit, rendimiento/benchmark y consultas DML/DDL.
- Gestión de conexiones (plan `conexiones-sqlite.md`) y exportación de resultados.

## 2. Entorno y precondiciones

| Elemento | Requisito |
|---|---|
| JDK | 25 (requerido por JavaFX 27 en `dev`; JDK 17 ya no basta para ejecutar la aplicación) |
| Maven | 3.8 o superior |
| Rama | `dev` actualizada (anotar commit SHA) |
| Arranque | `mvn javafx:run` |
| Verificación previa | `java -version` debe mostrar 25 y `mvn -version` debe reportar ese mismo JDK en la línea «Java version»; si no coincide, ajustar `JAVA_HOME` antes de ejecutar `mvn javafx:run` |
| Base de datos | Archivo SQLite local `prueba-async.db` (no requiere servidor) |
| MySQL/PostgreSQL | Solo para DB-ASYNC-13; servidor accesible y conexión ya guardada |

Precondiciones generales:
1. La aplicación abre sin errores en consola.
2. Existe una conexión SQLite activa a `prueba-async.db`.
3. Ejecutar una vez el script de preparación (sección 3.1).

## 3. Insumos embebidos listos para copiar

### 3.1 Preparación (SQLite)
```sql
CREATE TABLE IF NOT EXISTS producto (
  id INTEGER PRIMARY KEY,
  nombre TEXT NOT NULL,
  precio REAL NOT NULL
);
DELETE FROM producto;
INSERT INTO producto (id, nombre, precio) VALUES
  (1, 'Martillo', 35.50),
  (2, 'Clavos 2in', 12.00),
  (3, 'Destornillador', 18.75);
```

### 3.2 Consulta rápida
```sql
SELECT id, nombre, precio FROM producto ORDER BY id;
```

### 3.3 Consulta lenta (carga de varios segundos)
```sql
WITH RECURSIVE cnt(x) AS (
  SELECT 1
  UNION ALL
  SELECT x + 1 FROM cnt WHERE x < 30000000
)
SELECT COUNT(*) AS total, SUM(x * x % 7) AS checksum FROM cnt;
```
> Debe tardar entre 5 y 20 s. Si en tu equipo tarda menos de 5 s, sube el límite (`30000000`) y anota el valor usado. Devuelve una sola fila, así que no satura el panel de resultados.

### 3.4 Consulta muy lenta (para cancelar con calma)
```sql
WITH RECURSIVE cnt(x) AS (
  SELECT 1
  UNION ALL
  SELECT x + 1 FROM cnt WHERE x < 300000000
)
SELECT COUNT(*) AS total FROM cnt;
```
> Debe superar los 60 s si no se cancela.

### 3.5 Consulta con error de sintaxis
```sql
SELEC id FROM producto;
```

### 3.6 Consulta a tabla inexistente
```sql
SELECT * FROM tabla_que_no_existe;
```

### 3.7 Consulta sin filas
```sql
SELECT id, nombre FROM producto WHERE id = -1;
```

### 3.8 Consulta lenta MySQL / PostgreSQL
```sql
-- MySQL 8
SELECT SLEEP(15);
-- PostgreSQL 16
SELECT pg_sleep(15);
```

## 4. Casos de prueba

> Comportamiento verificado en el código de `dev`: durante la ejecución se muestra un spinner y el botón «Ejecutar (Ctrl+Enter)» queda deshabilitado. Al terminar, la barra de estado muestra el tiempo como `N ms` y las filas como `N filas`. Un error o una cancelación se muestran en la etiqueta de mensaje con `0 ms`. No hay contador de tiempo en vivo ni textos de estado «ejecutando/completado».
>
> **Casos que requieren cancelación (DB-ASYNC-04, 05, 06, 07 y 13):** `EjecutorQueryAsync.cancelarConsultaActiva()` existe, pero en `dev` ningún control de la interfaz la invoca. Si el ejecutor no encuentra un control de cancelación, registra el caso como **Bloqueado** y lo documenta como brecha (ver sección 6).

### DB-ASYNC-01
- **Tipo:** Válido
- **Escenario:** Consulta lenta sin bloquear la interfaz.
- **Datos de entrada:** consulta 3.3.
- **Pasos:**
  1. Pegar la consulta 3.3 en el editor SQL.
  2. Pulsar «Ejecutar (Ctrl+Enter)».
  3. Durante la ejecución, mover la ventana, redimensionarla y hacer scroll en el árbol de conexiones.
  4. Pasar el cursor sobre los botones de la barra de herramientas.
- **Resultado esperado:** se ve el spinner y el botón «Ejecutar» queda deshabilitado; la ventana responde en todo momento (sin «No responde» ni congelamiento de más de 1 s); el scroll y el hover funcionan; al terminar el spinner desaparece, el botón se habilita y el panel muestra una fila con `total = 30000000`.

### DB-ASYNC-02
- **Tipo:** Válido
- **Escenario:** Barra de estado y tiempo al terminar una consulta lenta.
- **Datos de entrada:** consulta 3.3.
- **Pasos:**
  1. Anotar lo que muestran las etiquetas de tiempo y filas antes de ejecutar.
  2. Ejecutar la consulta 3.3 y medir con un cronómetro externo desde el clic hasta que desaparece el spinner.
  3. Observar la barra de estado durante la ejecución y al terminar.
- **Resultado esperado:** durante la ejecución la barra no muestra el tiempo de la consulta nueva; al terminar muestra `N ms` y `1 filas`; `N` coincide con el cronómetro externo con una diferencia ≤ 1000 ms.

### DB-ASYNC-03
- **Tipo:** Válido
- **Escenario:** Consulta rápida actualiza tiempo y filas.
- **Datos de entrada:** consulta 3.2.
- **Pasos:**
  1. Ejecutar la consulta 3.2.
  2. Revisar el panel de resultados y la barra de estado.
- **Resultado esperado:** el panel muestra 3 filas (Martillo, Clavos 2in, Destornillador); la barra muestra `3 filas` y un tiempo `N ms` con N < 1000; el spinner no queda visible.

### DB-ASYNC-04
- **Tipo:** Borde
- **Escenario:** Cancelación de una consulta en curso.
- **Datos de entrada:** consulta 3.4.
- **Precondición:** existe un control de interfaz que invoca `cancelarConsultaActiva()`. Si no existe, registrar **Bloqueado**.
- **Pasos:**
  1. Ejecutar la consulta 3.4.
  2. Esperar 5 s.
  3. Activar la cancelación.
  4. Observar la barra de estado y el spinner durante 10 s.
- **Resultado esperado:** en menos de 3 s el spinner desaparece y la barra muestra el mensaje `Consulta cancelada por el usuario` con `0 ms`; el botón «Ejecutar» vuelve a estar habilitado; no se muestra un diálogo de error.

### DB-ASYNC-05
- **Tipo:** Borde
- **Escenario:** Nueva consulta inmediatamente después de cancelar.
- **Datos de entrada:** consulta 3.4, luego consulta 3.2.
- **Precondición:** la misma que DB-ASYNC-04.
- **Pasos:**
  1. Ejecutar la consulta 3.4 y cancelarla tras 3 s.
  2. Sin reiniciar la aplicación, ejecutar la consulta 3.2.
- **Resultado esperado:** la consulta 3.2 devuelve 3 filas; la barra muestra `3 filas` y un tiempo `N ms` propio, sin arrastrar el mensaje de cancelación.

### DB-ASYNC-06
- **Tipo:** Borde
- **Escenario:** Cancelar casi inmediatamente después de ejecutar.
- **Datos de entrada:** consulta 3.4.
- **Precondición:** la misma que DB-ASYNC-04.
- **Pasos:**
  1. Pulsar «Ejecutar (Ctrl+Enter)».
  2. Activar la cancelación lo más rápido posible (< 0,5 s).
- **Resultado esperado:** la consulta termina cancelada sin excepción en consola; el spinner no queda visible; se puede ejecutar otra consulta.

### DB-ASYNC-07
- **Tipo:** Borde
- **Escenario:** Doble activación de la cancelación.
- **Datos de entrada:** consulta 3.4.
- **Precondición:** la misma que DB-ASYNC-04.
- **Pasos:**
  1. Ejecutar la consulta 3.4.
  2. A los 3 s, activar la cancelación dos veces seguidas.
- **Resultado esperado:** una sola cancelación efectiva; no aparecen diálogos de error ni trazas de excepción en consola.

### DB-ASYNC-08
- **Tipo:** Borde
- **Escenario:** Intentar ejecutar mientras hay otra consulta en curso.
- **Datos de entrada:** consulta 3.3 y luego 3.2.
- **Pasos:**
  1. Ejecutar la consulta 3.3.
  2. Reemplazar el texto del editor por la consulta 3.2.
  3. Con la primera aún en curso, intentar pulsar «Ejecutar» y usar el atajo Ctrl+Enter.
- **Resultado esperado:** el botón está deshabilitado y el atajo no inicia una segunda ejecución; la primera termina normalmente con `total = 30000000`; la barra muestra el tiempo y las filas de una sola consulta. Si el atajo sí inicia una segunda ejecución, registrar **Falla** y anotar el comportamiento observado.

### DB-ASYNC-09
- **Tipo:** Borde
- **Escenario:** Consulta válida sin filas.
- **Datos de entrada:** consulta 3.7.
- **Pasos:**
  1. Ejecutar la consulta 3.7.
- **Resultado esperado:** el panel no muestra filas; la barra muestra `0 filas` y un tiempo `N ms` no negativo; el spinner no queda visible.

### DB-ASYNC-10
- **Tipo:** Inválido
- **Escenario:** Error de sintaxis SQL.
- **Datos de entrada:** consulta 3.5.
- **Pasos:**
  1. Ejecutar la consulta 3.5.
  2. Revisar el mensaje de la barra de estado.
  3. Ejecutar la consulta 3.2.
- **Resultado esperado:** la etiqueta de mensaje muestra un texto que contiene `SELEC` o `syntax error`; el tiempo muestra `0 ms`; el spinner desaparece y «Ejecutar» queda habilitado; la consulta 3.2 posterior funciona con normalidad.

### DB-ASYNC-11
- **Tipo:** Inválido
- **Escenario:** Tabla inexistente.
- **Datos de entrada:** consulta 3.6.
- **Pasos:**
  1. Ejecutar la consulta 3.6.
- **Resultado esperado:** la etiqueta de mensaje contiene `no such table: tabla_que_no_existe`; el spinner desaparece y el botón «Ejecutar» queda habilitado.

### DB-ASYNC-12
- **Tipo:** Inválido
- **Escenario:** Editor vacío.
- **Datos de entrada:** texto vacío (o solo espacios).
- **Pasos:**
  1. Borrar el contenido del editor.
  2. Pulsar «Ejecutar (Ctrl+Enter)».
- **Resultado esperado:** no se ejecuta ninguna consulta; se muestra un aviso o diálogo de error (por ejemplo con el texto `La sentencia SQL está vacía`); el spinner no queda visible, «Ejecutar» está habilitado y no hay excepción en consola. Anotar el mensaje exacto observado.

### DB-ASYNC-13
- **Tipo:** Borde (solo MySQL/PostgreSQL)
- **Escenario:** Cancelar una consulta lenta en un servidor remoto.
- **Datos de entrada:** consulta 3.8 según el motor.
- **Precondición:** la misma que DB-ASYNC-04.
- **Pasos:**
  1. Conectarse a la conexión MySQL o PostgreSQL guardada.
  2. Ejecutar `SELECT SLEEP(15);` (MySQL) o `SELECT pg_sleep(15);` (PostgreSQL).
  3. A los 3 s, activar la cancelación.
  4. Ejecutar `SELECT 1;`.
- **Resultado esperado:** la consulta se cancela en menos de 5 s sin esperar los 15 s; `SELECT 1;` devuelve 1 fila; la conexión sigue utilizable.

### DB-ASYNC-14
- **Tipo:** Borde
- **Escenario:** Estado de la barra tras un error que sigue a una consulta exitosa.
- **Datos de entrada:** consulta 3.2, luego consulta 3.6.
- **Pasos:**
  1. Ejecutar la consulta 3.2 y confirmar `3 filas` en la barra.
  2. Ejecutar la consulta 3.6.
  3. Revisar las etiquetas de filas, tiempo y mensaje.
- **Resultado esperado:** la barra muestra el mensaje de error y `0 ms`; la etiqueta de filas no sigue mostrando `3 filas` como si perteneciera a la consulta fallida. Si la etiqueta conserva el valor anterior, registrar **Falla**.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-ASYNC-01 | | | | |
| DB-ASYNC-02 | | | | |
| DB-ASYNC-03 | | | | |
| DB-ASYNC-04 | | | | |
| DB-ASYNC-05 | | | | |
| DB-ASYNC-06 | | | | |
| DB-ASYNC-07 | | | | |
| DB-ASYNC-08 | | | | |
| DB-ASYNC-09 | | | | |
| DB-ASYNC-10 | | | | |
| DB-ASYNC-11 | | | | |
| DB-ASYNC-12 | | | | |
| DB-ASYNC-13 | | | | |
| DB-ASYNC-14 | | | | |

## 6. Brechas conocidas en `dev`

- **Cancelación sin control en la interfaz:** `EjecutorQueryAsync.cancelarConsultaActiva()` existe, pero ningún control de la interfaz la invoca. Los casos DB-ASYNC-04, 05, 06, 07 y 13 quedan **Bloqueados** hasta que exista ese control.
- **`QueryTimer` sin uso en la interfaz:** el tiempo mostrado proviene de `ResultadoQuery.getTiempoMs()`. No hay contador de tiempo en vivo.
- **Sin textos de estado:** la barra muestra solo conexión, tiempo, filas y mensaje; durante la ejecución solo hay spinner y botón deshabilitado.
