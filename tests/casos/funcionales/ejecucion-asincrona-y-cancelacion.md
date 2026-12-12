# Plan de pruebas manuales: ejecución asíncrona, cancelación y barra de estado

## 1. Objetivo y alcance

**Objetivo:** verificar que las consultas largas no congelan la interfaz JavaFX, que la barra de estado informa estado y tiempo correctamente y que la cancelación deja la aplicación lista para ejecutar otra consulta.

**Cubierto**
- `src/main/java/edu/sisinf/estante/servicio/EjecutorQueryAsync.java`
- `src/main/java/edu/sisinf/estante/core/QueryTimer.java`
- `src/main/java/edu/sisinf/estante/controller/BarraEstadoController.java`
- Pantalla principal: editor SQL, botón de ejecutar, botón de cancelar, barra de estado, árbol de conexiones y panel de resultados.
- Motor SQLite (todos los casos) y MySQL/PostgreSQL (solo DB-ASYNC-13).

**Fuera de alcance**
- Pruebas unitarias JUnit, rendimiento/benchmark y consultas DML/DDL.
- Gestión de conexiones (plan `conexiones-sqlite.md`) y exportación de resultados.

## 2. Entorno y precondiciones

| Elemento | Requisito |
|---|---|
| JDK | 17 o superior |
| Maven | 3.8 o superior |
| Rama | `dev` actualizada (anotar commit SHA) |
| Arranque | `mvn javafx:run` |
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

> Los textos entre «…» (estado, botón de cancelar) deben coincidir con la implementación vigente en `dev`.

### DB-ASYNC-01
- **Tipo:** Válido
- **Escenario:** Consulta lenta sin bloquear la interfaz.
- **Datos de entrada:** consulta 3.3.
- **Pasos:**
  1. Pegar la consulta 3.3 en el editor SQL.
  2. Pulsar «Ejecutar».
  3. Durante la ejecución, mover la ventana, redimensionarla y hacer scroll en el árbol de conexiones.
  4. Pasar el cursor sobre los botones de la barra de herramientas.
- **Resultado esperado:** la ventana responde en todo momento (sin «No responde» ni congelamiento de más de 1 s); el scroll y el hover funcionan; al terminar aparece una fila con `total = 30000000`.

### DB-ASYNC-02
- **Tipo:** Válido
- **Escenario:** Barra de estado y tiempo durante y después de una consulta lenta.
- **Datos de entrada:** consulta 3.3.
- **Pasos:**
  1. Ejecutar la consulta 3.3.
  2. Observar la barra de estado cada 2 s hasta que termine.
  3. Anotar el estado y el tiempo final mostrados.
  4. Comparar el tiempo final con un cronómetro externo.
- **Resultado esperado:** durante la ejecución la barra muestra «estado ejecutando» y el tiempo aumenta de forma continua; al terminar pasa a «estado completado» y el tiempo se detiene; la diferencia con el cronómetro es ≤ 1 s.

### DB-ASYNC-03
- **Tipo:** Válido
- **Escenario:** Consulta rápida actualiza estado, tiempo y filas.
- **Datos de entrada:** consulta 3.2.
- **Pasos:**
  1. Ejecutar la consulta 3.2.
  2. Revisar el panel de resultados y la barra de estado.
- **Resultado esperado:** el panel muestra 3 filas (Martillo, Clavos 2in, Destornillador); la barra indica estado completado con un tiempo menor a 1 s.

### DB-ASYNC-04
- **Tipo:** Válido
- **Escenario:** Cancelación de una consulta en curso.
- **Datos de entrada:** consulta 3.4.
- **Pasos:**
  1. Ejecutar la consulta 3.4.
  2. Esperar 5 s.
  3. Pulsar «Cancelar».
  4. Observar la barra de estado durante 10 s.
- **Resultado esperado:** en menos de 3 s la barra muestra «estado cancelado»; el tiempo deja de aumentar; el panel de resultados no muestra datos; el botón «Ejecutar» vuelve a estar habilitado y «Cancelar» deshabilitado.

### DB-ASYNC-05
- **Tipo:** Válido
- **Escenario:** Nueva consulta inmediatamente después de cancelar.
- **Datos de entrada:** consulta 3.4, luego consulta 3.2.
- **Pasos:**
  1. Ejecutar la consulta 3.4 y cancelarla tras 3 s.
  2. Sin reiniciar la aplicación, ejecutar la consulta 3.2.
- **Resultado esperado:** la consulta 3.2 devuelve 3 filas; la barra pasa a completado con un tiempo nuevo que no arrastra el de la consulta cancelada.

### DB-ASYNC-06
- **Tipo:** Borde
- **Escenario:** Cancelar casi inmediatamente después de ejecutar.
- **Datos de entrada:** consulta 3.4.
- **Pasos:**
  1. Pulsar «Ejecutar».
  2. Pulsar «Cancelar» lo más rápido posible (< 0,5 s).
- **Resultado esperado:** la consulta termina cancelada sin excepción en consola; la barra no queda en «ejecutando»; se puede ejecutar otra consulta.

### DB-ASYNC-07
- **Tipo:** Borde
- **Escenario:** Doble clic en «Cancelar».
- **Datos de entrada:** consulta 3.4.
- **Pasos:**
  1. Ejecutar la consulta 3.4.
  2. A los 3 s, hacer doble clic rápido en «Cancelar».
- **Resultado esperado:** una sola cancelación efectiva; no aparecen diálogos de error ni trazas en consola; la barra muestra cancelado una vez.

### DB-ASYNC-08
- **Tipo:** Borde
- **Escenario:** Intentar ejecutar mientras hay otra consulta en curso.
- **Datos de entrada:** consulta 3.3 y luego 3.2.
- **Pasos:**
  1. Ejecutar la consulta 3.3.
  2. Reemplazar el texto del editor por la consulta 3.2.
  3. Intentar pulsar «Ejecutar» (o usar su atajo de teclado) antes de que termine la primera.
- **Resultado esperado:** la segunda ejecución queda bloqueada (botón deshabilitado) o rechazada con aviso; la primera termina normalmente con `total = 30000000`; no se mezclan resultados ni tiempos.

### DB-ASYNC-09
- **Tipo:** Borde
- **Escenario:** Consulta válida sin filas.
- **Datos de entrada:** consulta 3.7.
- **Pasos:**
  1. Ejecutar la consulta 3.7.
- **Resultado esperado:** el panel muestra las columnas `id` y `nombre` sin filas; la barra indica completado, 0 filas y un tiempo visible (no vacío ni negativo).

### DB-ASYNC-10
- **Tipo:** Inválido
- **Escenario:** Error de sintaxis SQL.
- **Datos de entrada:** consulta 3.5.
- **Pasos:**
  1. Ejecutar la consulta 3.5.
  2. Revisar el mensaje de error y la barra de estado.
  3. Ejecutar la consulta 3.2.
- **Resultado esperado:** se muestra un mensaje de error que menciona `SELEC` o «syntax error»; la barra pasa a «estado error» y el cronómetro se detiene; la consulta 3.2 posterior funciona con normalidad.

### DB-ASYNC-11
- **Tipo:** Inválido
- **Escenario:** Tabla inexistente.
- **Datos de entrada:** consulta 3.6.
- **Pasos:**
  1. Ejecutar la consulta 3.6.
- **Resultado esperado:** error «no such table: tabla_que_no_existe»; la barra queda en estado error; los botones vuelven a su estado inicial.

### DB-ASYNC-12
- **Tipo:** Inválido
- **Escenario:** Editor vacío.
- **Datos de entrada:** texto vacío (o solo espacios).
- **Pasos:**
  1. Borrar el contenido del editor.
  2. Pulsar «Ejecutar».
- **Resultado esperado:** no se inicia ninguna ejecución (o aparece un aviso claro); la barra no queda en «ejecutando»; no hay excepción en consola.

### DB-ASYNC-13
- **Tipo:** Borde (solo MySQL/PostgreSQL)
- **Escenario:** Cancelar una consulta lenta en un servidor remoto.
- **Datos de entrada:** consulta 3.8 según el motor.
- **Pasos:**
  1. Conectarse a la conexión MySQL o PostgreSQL guardada.
  2. Ejecutar `SELECT SLEEP(15);` (MySQL) o `SELECT pg_sleep(15);` (PostgreSQL).
  3. A los 3 s, pulsar «Cancelar».
  4. Ejecutar `SELECT 1;`.
- **Resultado esperado:** la barra pasa a cancelado en menos de 5 s sin esperar los 15 s; la consulta `SELECT 1;` devuelve 1 fila; la conexión sigue utilizable.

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
