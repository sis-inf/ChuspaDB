
# Plan de pruebas manuales: visor tabular de resultados y panel de estadísticas

## 1. Objetivo y alcance

Validar manualmente el correcto funcionamiento del visor tabular de resultados SQL y del panel de estadísticas de ChuspaDB, verificando la presentación de datos, el ordenamiento de columnas, la actualización de resultados y la exactitud de las métricas de ejecución.

### Funcionalidades cubiertas

- Renderizado de enteros, números decimales y fechas.
- Visualización de textos largos y caracteres UTF-8, incluidos emojis.
- Presentación de valores NULL.
- Ordenamiento ascendente y descendente por columna.
- Visualización de consultas sin registros.
- Actualización de la tabla después de ejecutar una nueva consulta.
- Funcionamiento de la paginación de resultados.
- Conteo de consultas exitosas y fallidas.
- Cálculo del tiempo promedio de ejecución.
- Identificación del máximo número de filas retornadas.

### Pantallas y componentes incluidos

- Ventana principal de ChuspaDB.
- Editor SQL: `PanelEditorSQL.fxml`.
- Visor de resultados: `PanelResultadoQuery.fxml`.
- Panel de estadísticas: `PanelEstadisticas.fxml`.
- Barra de estado: `BarraEstado.fxml`.

### Archivos de implementación de referencia

- `src/main/java/edu/sisinf/estante/controller/PanelResultadoQueryController.java`
- `src/main/java/edu/sisinf/estante/controller/PanelEstadisticasController.java`
- `src/main/java/edu/sisinf/estante/modelo/ResultadoQuery.java`

### Fuera del alcance

- Pruebas de exportación CSV, JSON y Excel.
- Administración de conexiones.
- Pruebas de rendimiento y carga.
- Pruebas de generación automática de consultas SQL.
- Persistencia del historial de consultas.

El conteo de columnas se verificará directamente en el visor tabular, ya que el panel de estadísticas actualmente no dispone de una métrica específica para columnas.

---

## 2. Entorno y precondiciones

### Requisitos del entorno

- Sistema operativo: Windows, Linux o macOS.
- JDK 25 requerido para ejecutar la aplicación con JavaFX 27.
- Apache Maven 3.8 o superior.
- Proyecto ChuspaDB actualizado desde la rama `dev`.
- Base de datos SQLite en un archivo local.

### Preparación del entorno

1. Abrir el proyecto ChuspaDB.
2. Verificar que se encuentre trabajando sobre la rama `dev`.
3. Abrir una terminal en la carpeta raíz del proyecto.
4. Comprobar la instalación de JDK 25 y Maven mediante los siguientes comandos:

```bash
java -version
javac -version
mvn -version
```

5. Verificar que Java y el compilador correspondan a la versión 25 y que Maven utilice el mismo JDK.
6. Comprobar que la variable de entorno `JAVA_HOME` apunte al directorio de instalación del JDK 25.
7. Ejecutar el siguiente comando para iniciar la aplicación:

```bash
mvn javafx:run
```

8. Esperar que se abra la ventana principal de ChuspaDB.
9. Crear o seleccionar una conexión SQLite utilizando un archivo local.
10. Abrir la conexión y verificar que el editor SQL esté disponible.
11. Comprobar que el visor de resultados y el panel de estadísticas estén disponibles.

### Consideraciones

- Las pruebas se realizarán principalmente con SQLite local.
- No se requiere un servidor externo para los casos definidos.
- No se necesita modificar archivos fuente para ejecutar los casos.
- Para las pruebas de estadísticas se recomienda limpiar previamente las estadísticas de sesión.
- Los tiempos de ejecución se registrarán según los valores reales mostrados por la aplicación.

---

## 3. Casos de prueba

### DB-RES-01: Renderizado de valores enteros

**Tipo:** Válido.

**Escenario:** Verificar que el visor muestre correctamente valores enteros positivos, negativos y de límite superior.

**Datos de entrada concretos:**

```sql
SELECT
    0 AS cero,
    -25 AS negativo,
    2147483647 AS maximo;
```

**Pasos de ejecución:**

1. Abrir una conexión SQLite.
2. Ingresar la consulta en el editor SQL.
3. Ejecutar la consulta.
4. Observar las columnas y los valores mostrados.

**Resultado esperado verificable:**

- Se muestra una fila con tres columnas.
- Los valores aparecen como `0`, `-25` y `2147483647`.
- No se producen errores de conversión ni pérdida de información.

---

### DB-RES-02: Renderizado de números decimales

**Tipo:** Válido.

**Escenario:** Comprobar la presentación de números decimales positivos y negativos.

**Datos de entrada concretos:**

```sql
SELECT
    1234.56 AS positivo,
    -0.75 AS negativo;
```

**Pasos de ejecución:**

1. Ingresar la consulta en el editor SQL.
2. Ejecutarla.
3. Revisar los valores de ambas columnas.

**Resultado esperado verificable:**

- Se muestran dos columnas y una fila.
- El valor positivo aparece como `1234.56`.
- El valor negativo aparece como `-0.75`.
- No se eliminan los decimales ni se convierten en valores enteros.

---

### DB-RES-03: Renderizado de fechas

**Tipo:** Válido.

**Escenario:** Verificar que el visor presente correctamente fechas en diferentes formatos.

**Datos de entrada concretos:**

```sql
SELECT
    date('2026-12-10') AS fecha_iso,
    '10/12/2026' AS fecha_local;
```

**Pasos de ejecución:**

1. Ingresar la consulta.
2. Ejecutarla.
3. Observar las dos columnas del resultado.

**Resultado esperado verificable:**

- Se muestran las fechas `2026-12-10` y `10/12/2026`.
- Los valores se conservan sin alteraciones.
- No aparecen errores de representación.

---

### DB-RES-04: Renderizado de textos largos

**Tipo:** Borde.

**Escenario:** Comprobar que el visor pueda presentar cadenas de texto extensas.

**Datos de entrada concretos:**

```sql
SELECT printf('%0500d', 7) AS texto_largo;
```

**Pasos de ejecución:**

1. Ingresar la consulta.
2. Ejecutarla.
3. Seleccionar la columna `texto_largo`.
4. Ampliar el ancho de la columna para inspeccionar su contenido.

**Resultado esperado verificable:**

- Se muestra una fila con una cadena de 500 caracteres.
- El texto conserva todos sus caracteres.
- El contenido no se pierde por el tamaño de la cadena.
- Si la columna es estrecha, puede existir recorte visual, pero el valor completo debe conservarse.

---

### DB-RES-05: Caracteres UTF-8 y emojis

**Tipo:** Válido.

**Escenario:** Verificar la visualización de caracteres especiales, tildes, símbolos y emojis.

**Datos de entrada concretos:**

```sql
SELECT 'áéíóú Ññ ü — 😀 🐶' AS texto_utf8;
```

**Pasos de ejecución:**

1. Ingresar la consulta.
2. Ejecutarla.
3. Observar el contenido de la columna.

**Resultado esperado verificable:**

- Los caracteres acentuados se muestran correctamente.
- Se conserva la letra ñ y los demás caracteres especiales.
- Los emojis se representan correctamente cuando la fuente del sistema dispone de sus respectivos glifos.
- No se reemplazan los caracteres por signos de interrogación.

---

### DB-RES-06: Presentación de valores NULL

**Tipo:** Borde.

**Escenario:** Comprobar el tratamiento de valores nulos dentro de una fila.

**Datos de entrada concretos:**

```sql
SELECT
    NULL AS valor_nulo,
    'dato' AS valor_presente;
```

**Pasos de ejecución:**

1. Ingresar la consulta.
2. Ejecutarla.
3. Observar ambas columnas.

**Resultado esperado verificable:**

- Se muestran dos columnas.
- La celda correspondiente a `NULL` aparece vacía.
- La segunda columna muestra `dato`.
- No se produce una excepción por el valor nulo.

---

### DB-RES-07: Ordenamiento por columna

**Tipo:** Válido.

**Escenario:** Comprobar el ordenamiento ascendente y descendente de los registros.

**Datos de entrada concretos:**

```sql
SELECT 'Carla' AS nombre, 30 AS edad
UNION ALL
SELECT 'Ana', 20
UNION ALL
SELECT 'Bruno', 25;
```

**Pasos de ejecución:**

1. Ejecutar la consulta.
2. Observar el orden inicial de los registros.
3. Hacer clic en el encabezado de la columna `edad`.
4. Verificar el orden ascendente.
5. Hacer clic nuevamente en el mismo encabezado.
6. Verificar el orden descendente.

**Resultado esperado verificable:**

- Orden ascendente: Ana (20), Bruno (25), Carla (30).
- Orden descendente: Carla (30), Bruno (25), Ana (20).
- Los nombres permanecen asociados a sus respectivas edades.

---

### DB-RES-08: Consulta sin resultados

**Tipo:** Borde.

**Escenario:** Verificar el comportamiento del visor cuando una consulta no devuelve registros.

**Datos de entrada concretos:**

```sql
SELECT id, nombre
FROM (
    SELECT 1 AS id, 'Ana' AS nombre
)
WHERE 1 = 0;
```

**Pasos de ejecución:**

1. Ingresar la consulta.
2. Ejecutarla.
3. Observar la tabla y el indicador de estado.

**Resultado esperado verificable:**

- Se muestran las columnas `id` y `nombre`.
- No aparecen filas de datos.
- El estado indica `0 filas` y el tiempo de ejecución.
- No se presenta un error de consulta.
- La paginación muestra una única página.

---

### DB-RES-09: Actualización después de una nueva consulta

**Tipo:** Válido.

**Escenario:** Comprobar que los resultados anteriores sean reemplazados al ejecutar una nueva consulta.

**Datos de entrada concretos:**

Primera consulta:

```sql
SELECT 1 AS anterior;
```

Segunda consulta:

```sql
SELECT 'nuevo' AS estado, 2 AS codigo;
```

**Pasos de ejecución:**

1. Ejecutar la primera consulta.
2. Comprobar que aparece la columna `anterior`.
3. Ejecutar la segunda consulta.
4. Observar nuevamente el visor.

**Resultado esperado verificable:**

- La columna `anterior` desaparece.
- Se muestran únicamente las columnas `estado` y `codigo`.
- Aparece una fila con los valores `nuevo` y `2`.
- No se mezclan los registros de ambas consultas.

---

### DB-RES-10: Paginación de resultados

**Tipo:** Borde.

**Escenario:** Verificar el funcionamiento de la paginación con una cantidad superior a 50 registros.

**Datos de entrada concretos:**

```sql
WITH RECURSIVE numeros(x) AS (
    SELECT 1
    UNION ALL
    SELECT x + 1
    FROM numeros
    WHERE x < 120
)
SELECT x AS numero
FROM numeros;
```

**Pasos de ejecución:**

1. Ejecutar la consulta.
2. Comprobar la cantidad inicial de registros.
3. Verificar que se muestre la primera página.
4. Presionar el botón `Siguiente`.
5. Avanzar hasta la tercera página.
6. Cambiar el tamaño de página a 100.
7. Volver a comprobar la distribución de registros.

**Resultado esperado verificable:**

- Se obtienen 120 registros.
- Con el tamaño inicial de 50 se muestran:
  - Página 1: 50 registros.
  - Página 2: 50 registros.
  - Página 3: 20 registros.
- Con tamaño de página 100 se muestran 100 y 20 registros respectivamente.
- Los botones anterior y siguiente se habilitan o deshabilitan según corresponda.
- No se pierden ni duplican registros durante la navegación.

---

### DB-RES-11: Exactitud de las estadísticas de sesión

**Tipo:** Válido.

**Escenario:** Comprobar el conteo de consultas, resultados exitosos, fallidos, tiempo promedio y máximo de filas.

**Datos de entrada concretos:**

Primera consulta:

```sql
SELECT 1 AS id
UNION ALL
SELECT 2;
```

Segunda consulta:

```sql
SELECT 'A' AS nombre, 10 AS valor
UNION ALL
SELECT 'B', 20
UNION ALL
SELECT 'C', 30;
```

Tercera consulta:

```sql
SELECT 1 AS id
WHERE 1 = 0;
```

Cuarta consulta:

```sql
SELECT *
FROM tabla_inexistente_db_res;
```

**Pasos de ejecución:**

1. Limpiar las estadísticas de la sesión.
2. Ejecutar la primera consulta y registrar su tiempo como T1.
3. Ejecutar la segunda consulta y registrar su tiempo como T2.
4. Ejecutar la tercera consulta y registrar su tiempo como T3.
5. Ejecutar la cuarta consulta, que debe producir un error.
6. Esperar que el panel de estadísticas termine de actualizarse.
7. Comparar los valores mostrados con los resultados obtenidos.

**Resultado esperado verificable:**

- Total de consultas: 4.
- Consultas exitosas: 3.
- Consultas fallidas: 1.
- Máximo de filas: 3.
- Tiempo promedio:

```text
Tiempo promedio = (T1 + T2 + T3 + 0) / 4
```

El resultado se expresa en milisegundos y utiliza división entera, según la implementación actual.

Además:

- Primera consulta: 2 filas y 1 columna.
- Segunda consulta: 3 filas y 2 columnas.
- Tercera consulta: 0 filas y 1 columna.
- La consulta fallida se registra como un resultado de error con tiempo de 0 ms.

El número de columnas se verifica directamente en el visor, porque actualmente no existe un contador de columnas en el panel de estadísticas.

---

### DB-RES-12: Manejo de errores de sintaxis SQL

**Tipo:** Inválido.

**Escenario:** Verificar el comportamiento de la aplicación ante una sentencia SQL incorrecta.

**Datos de entrada concretos:**

```sql
SELEC FROM;
```

**Pasos de ejecución:**

1. Ingresar la sentencia incorrecta.
2. Ejecutarla.
3. Observar el mensaje presentado por la aplicación.
4. Revisar las estadísticas de sesión.

**Resultado esperado verificable:**

- La aplicación identifica el error de sintaxis.
- Se muestra un mensaje de error SQL.
- No se cierra la aplicación.
- La consulta fallida se registra en las estadísticas.
- El contador de consultas fallidas aumenta en una unidad.

---

### DB-RES-13: Limpieza del visor después de un error

**Tipo:** Inválido.

**Escenario:** Comprobar que una consulta fallida no conserve resultados anteriores como si fueran actuales.

**Datos de entrada concretos:**

Primera consulta:

```sql
SELECT 100 AS resultado_valido;
```

Segunda consulta:

```sql
SELECT *
FROM tabla_inexistente_db_res;
```

**Pasos de ejecución:**

1. Ejecutar la primera consulta.
2. Comprobar que aparece el valor `100`.
3. Ejecutar la segunda consulta.
4. Observar el visor y el mensaje de estado.

**Resultado esperado verificable:**

- La aplicación identifica el error de la segunda consulta.
- Se eliminan las columnas y filas del resultado anterior.
- El visor no presenta `100` como resultado de la consulta fallida.
- Se muestra el mensaje de error correspondiente.
- La consulta fallida queda registrada en las estadísticas.

---

## 4. Plantilla de registro de resultados

La siguiente tabla se utilizará durante la ejecución manual de los casos de prueba.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| | | | | |

