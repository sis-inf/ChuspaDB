# 8. Visor de resultados y estadísticas

> Aprende a leer la tabla de resultados de tus consultas y a interpretar las métricas del panel de estadísticas de la sesión.

## Propósito y qué aprenderás en este capítulo

Cada vez que ejecutas una sentencia SQL, ChuspaDB te muestra lo que pasó en dos lugares: el **visor de resultados**, debajo del editor SQL, y el panel **Estadísticas de la sesión**, en la columna derecha de la ventana. En este capítulo aprenderás a:

- Leer la tabla de resultados y la línea de estado que la acompaña.
- Reconocer cómo aparecen los valores `NULL` (celdas sin dato).
- Ordenar los resultados haciendo clic en los encabezados de columna.
- Moverte entre páginas cuando una consulta devuelve muchas filas.
- Entender qué ves cuando una consulta no devuelve ninguna fila.
- Interpretar cada una de las cinco métricas del panel de estadísticas y reiniciarlas.

**Requisitos previos**

- Tener ChuspaDB abierto ([capítulo 1](../01-instalacion-y-modo-portable/README.md)) y conocer las zonas de la ventana ([capítulo 2](../02-interfaz-principal-y-paneles/README.md)).
- Tener una conexión abierta. Los ejemplos usan una base SQLite con los datos de prueba del archivo `examples/datos-prueba.sql` del proyecto (tablas `productos` y `clientes`); consulta el [capítulo 3](../03-gestion-de-conexiones-sqlite/README.md).
- Saber escribir y ejecutar una consulta `SELECT` ([capítulo 6](../06-editor-sql-y-consultas-select/README.md)).

## Explicación detallada paso a paso

### 1. Ubicar el visor de resultados

El visor ocupa la parte inferior de la zona central, justo debajo del editor SQL. Puedes agrandarlo arrastrando la línea divisoria que lo separa del editor. Tiene dos partes:

1. **Barra superior del visor**, con, de izquierda a derecha:
   - La **línea de estado** del resultado. Al abrir la aplicación dice `Listo`.
   - El botón **Exportar CSV...**, que se activa cuando hay un resultado de consulta `SELECT`.
   - El texto **Filas por página:** y una lista desplegable con los valores `50`, `100` y `500`.
   - Los botones **Anterior** y **Siguiente**, con el indicador `Página X de Y` entre ambos.
2. **La tabla de resultados**, que ocupa el resto del espacio.

### 2. Ejecutar una consulta y leer la tabla

1. Escribe tu consulta en el editor SQL.
2. Pulsa **Ejecutar (Ctrl+Enter)** o la combinación `Ctrl` + `Enter`.
3. Cuando la consulta termina, la tabla se llena así:
   - Cada **columna** lleva como título el nombre de la columna devuelta por la consulta. Si usas un alias (`AS precio_final`), verás el alias.
   - Cada **fila** es un registro devuelto por la base de datos, en el orden en que la base de datos lo entregó.
4. La línea de estado muestra cuántas filas se obtuvieron y cuánto tardó la consulta, por ejemplo: `5 filas (3 ms)`.

La barra de estado de la parte inferior de la ventana también refleja el tiempo y el número de filas de la última ejecución.

**Según el tipo de sentencia, el visor se comporta de forma distinta:**

| Sentencia que ejecutas | Qué muestra la tabla | Qué dice la línea de estado | Botón Exportar |
| --- | --- | --- | --- |
| `SELECT` con resultados | Columnas y filas | `N filas (X ms)` | Activo |
| `SELECT` sin resultados | Solo los encabezados de columna | `0 filas (X ms)` | Activo |
| `INSERT`, `UPDATE`, `DELETE`, `CREATE`, etc. | La tabla queda vacía, sin columnas | `N filas afectadas (X ms)` | Desactivado |
| Una sentencia con error | La tabla queda vacía | El mensaje de error | Desactivado |

### 3. Reconocer los valores `NULL`

`NULL` significa «sin dato»: la columna no tiene ningún valor para ese registro. En el visor, **un `NULL` se muestra como una celda en blanco**; no aparece la palabra `NULL`.

Ten en cuenta que un texto vacío (`''`) también se ve como una celda en blanco, así que a simple vista no puedes distinguir uno de otro. Si necesitas saber con certeza cuál es cuál:

- Filtra con `IS NULL` o `IS NOT NULL`, por ejemplo: `SELECT * FROM clientes WHERE email IS NULL;`
- Reemplaza el `NULL` por un texto visible:
  - En SQLite y MySQL: `SELECT nombre, IFNULL(email, '(sin email)') AS email FROM clientes;`
  - En PostgreSQL, MySQL y SQLite: `SELECT nombre, COALESCE(email, '(sin email)') AS email FROM clientes;`

### 4. Ordenar por columnas

Puedes reordenar los resultados sin volver a ejecutar la consulta:

1. Haz **clic en el encabezado** de una columna: las filas se ordenan de menor a mayor y aparece una pequeña flecha en el encabezado.
2. Haz **un segundo clic**: el orden pasa a ser de mayor a menor.
3. Haz **un tercer clic**: se quita el ordenamiento y las filas vuelven al orden original.
4. Para ordenar por varias columnas a la vez, mantén pulsada la tecla `Shift` mientras haces clic en los encabezados adicionales.

Detalles importantes del ordenamiento:

- **Solo ordena la página que estás viendo.** Si el resultado tiene varias páginas, el clic en el encabezado ordena únicamente las filas visibles. Al cambiar de página o de tamaño de página, el ordenamiento se pierde. Para ordenar todo el resultado, usa `ORDER BY` en tu consulta.
- En orden ascendente, las celdas con `NULL` aparecen **primero**.
- Los números se ordenan por su valor. Los textos se ordenan carácter por carácter, por lo que las mayúsculas quedan antes que las minúsculas y las letras con tilde pueden quedar al final. Si necesitas un orden alfabético exacto, usa `ORDER BY` en la consulta.

### 5. Navegar entre páginas

ChuspaDB carga todas las filas del resultado, pero las muestra en bloques para que la tabla siga siendo cómoda de usar:

1. Por defecto se muestran **50 filas por página**.
2. Para cambiarlo, elige `50`, `100` o `500` en **Filas por página:**. La tabla vuelve a la primera página.
3. Pulsa **Siguiente** o **Anterior** para avanzar o retroceder. El indicador `Página X de Y` te dice dónde estás.
4. **Anterior** se desactiva en la primera página y **Siguiente** en la última.

Cambiar de página no vuelve a ejecutar la consulta: los datos ya están cargados. La línea de estado siempre muestra el **total** de filas del resultado, no solo las de la página actual.

### 6. Consultas que no devuelven filas

Cuando un `SELECT` es correcto pero ningún registro cumple las condiciones:

- La tabla muestra **los encabezados de las columnas**, sin filas, con un mensaje en el centro que indica que no hay contenido (el texto exacto depende del idioma de tu sistema).
- La línea de estado dice `0 filas (X ms)`.
- El indicador de página muestra `Página 1 de 1` y ambos botones de navegación quedan desactivados.

Esto **no es un error**: la consulta se ejecutó bien y cuenta como exitosa en las estadísticas. Si esperabas resultados, revisa las condiciones del `WHERE` (consulta la sección de errores frecuentes).

### 7. Exportar desde el visor

El botón **Exportar CSV...** abre un menú con tres opciones: **Exportar a CSV...**, **Exportar a JSON...** y **Exportar a Excel...**. El menú puede aparecer cerca de la esquina superior izquierda de la ventana en lugar de junto al botón; búscalo allí si no lo ves. La exportación incluye **todas** las filas del resultado, no solo la página visible. Los detalles están en el [capítulo 11](../11-exportacion-csv-json-excel/README.md).

### 8. El panel de estadísticas de la sesión

En la columna derecha de la ventana está el panel **Estadísticas de la sesión**. Se actualiza automáticamente después de cada ejecución y muestra cinco métricas:

| Métrica | Qué significa | Qué cuenta |
| --- | --- | --- |
| **Total de queries:** | Número de intentos de ejecución registrados en la sesión. | La suma de exitosas y fallidas. |
| **Queries exitosas:** | Sentencias que se ejecutaron sin error. | Cualquier `SELECT` correcto (aunque devuelva 0 filas) y cualquier `INSERT`, `UPDATE`, `DELETE`, etc. correcto. |
| **Queries fallidas:** | Intentos que terminaron en error. | Errores de SQL (tabla inexistente, error de sintaxis), pulsar Ejecutar con el editor vacío, ejecutar sin una conexión abierta y fallos al abrir una conexión. |
| **Tiempo promedio (ms):** | Tiempo medio de ejecución, en milisegundos, redondeado hacia abajo. | Suma de los tiempos de todas las ejecuciones dividida entre el **total**. Las fallidas se cuentan con `0 ms`, por lo que bajan el promedio. |
| **Máximo de filas retornadas:** | El número de filas más alto obtenido en una sola ejecución. | Para un `SELECT`, las filas devueltas; para `INSERT`, `UPDATE` o `DELETE`, las filas afectadas. |

Lo que **no** se cuenta en las estadísticas:

- Una consulta que cancelas mientras se ejecuta.
- Una operación que cancelas en el diálogo de confirmación de seguridad (por ejemplo, un `DELETE` que decides no confirmar; consulta el [capítulo 7](../07-operaciones-dml-y-confirmacion-segura/README.md)).

**Reiniciar las estadísticas:** abre el menú **Sesión** y elige **Limpiar estadísticas**. Todas las métricas vuelven a `0` (el tiempo promedio a `0 ms`). Las estadísticas tampoco se guardan al cerrar ChuspaDB: cada vez que abres la aplicación empiezan desde cero.

## Ejemplos completos de principio a fin

Antes de empezar, abre una conexión SQLite a una base de datos en la que hayas cargado `examples/datos-prueba.sql`. Ese script crea la tabla `productos` (5 productos) y la tabla `clientes` (5 clientes). Los tiempos en milisegundos que veas pueden ser distintos a los de las capturas, según tu equipo.

### Ejemplo 1: encontrar clientes con datos incompletos (valores `NULL`)

**Datos de entrada:** la tabla `clientes` con sus 5 registros, a la que añadirás un cliente sin email ni fecha de registro.

1. En el editor SQL, escribe y ejecuta con `Ctrl` + `Enter`:

   ```sql
   INSERT INTO clientes (id, nombre, email, fecha_registro)
   VALUES (6, 'Jorge Quispe', NULL, NULL);
   ```

   La tabla queda vacía y la línea de estado dice `1 filas afectadas (X ms)`.

2. Borra el editor y ejecuta:

   ```sql
   SELECT * FROM clientes ORDER BY id;
   ```

3. **Resultado obtenido:** la línea de estado muestra `6 filas (X ms)`. La tabla tiene las columnas `id`, `nombre`, `email` y `fecha_registro`. Las filas 1 a 5 tienen todos sus datos; en la fila 6 (`Jorge Quispe`) las celdas de `email` y `fecha_registro` aparecen **en blanco**, porque contienen `NULL`.

   ![Tabla de resultados de la consulta SELECT sobre clientes, con seis filas; en la última fila, Jorge Quispe, las celdas de email y fecha_registro aparecen en blanco porque contienen NULL](./captura-01-tabla-con-valores-null.png)

   En la captura se ve la barra superior del visor con `6 filas (X ms)`, el botón **Exportar CSV...** activo, `Filas por página:` en `50` e indicador `Página 1 de 1`. En la tabla, la última fila muestra el `id` 6 y el nombre `Jorge Quispe`, y sus dos últimas celdas están vacías.

### Ejemplo 2: una búsqueda sin resultados y su efecto en las estadísticas

**Datos de entrada:** la tabla `productos`, cuyo producto más caro es `Laptop Ultraligera` a `899.99`.

1. Abre el menú **Sesión** y elige **Limpiar estadísticas**. Todas las métricas del panel derecho quedan en `0`.
2. Ejecuta:

   ```sql
   SELECT * FROM productos;
   ```

   **Resultado:** `5 filas (X ms)`, con las columnas `id`, `nombre`, `precio` y `stock`.

4. Ejecuta una consulta con un error intencional (el nombre de la tabla está mal escrito):

   ```sql
   SELECT * FROM producto;
   ```

   **Resultado:** la tabla queda vacía y la línea de estado muestra el mensaje de error de SQLite, que indica que no existe la tabla `producto`.

5. Ejecuta una actualización:

   ```sql
   UPDATE productos SET stock = stock + 1 WHERE stock < 10;
   ```

   **Resultado:** `2 filas afectadas (X ms)`, porque solo `Monitor 24 Pulgadas` (stock 7) y `Laptop Ultraligera` (stock 3) tienen menos de 10 unidades. Como la sentencia tiene `WHERE`, no aparece el diálogo de confirmación.

6. **Resultado final en el panel Estadísticas de la sesión:**

   | Métrica | Valor | Por qué |
   | --- | --- | --- |
   | Total de queries: | `4` | Se ejecutaron 4 sentencias. |
   | Queries exitosas: | `3` | Los dos `SELECT` (incluido el de 0 filas) y el `UPDATE`. |
   | Queries fallidas: | `1` | El `SELECT` sobre la tabla inexistente. |
   | Tiempo promedio (ms): | Tiempos sumados ÷ 4 | La consulta fallida suma `0 ms`. |
   | Máximo de filas retornadas: | `5` | El primer `SELECT` devolvió 5 filas, más que las 2 afectadas por el `UPDATE`. |

   ![Panel Estadísticas de la sesión después de cuatro ejecuciones: total de queries 4, queries exitosas 3, queries fallidas 1, tiempo promedio en milisegundos y máximo de filas retornadas 5](./captura-03-panel-estadisticas.png)

   En la captura se ve el panel de la columna derecha con el título **Estadísticas de la sesión** y las cinco métricas con los valores de la tabla anterior.

## Errores frecuentes y consejos prácticos

| Problema | Por qué ocurre | Cómo resolverlo |
| --- | --- | --- |
| No sé si una celda vacía es `NULL` o un texto vacío. | El visor muestra ambos como una celda en blanco. | Filtra con `WHERE columna IS NULL` o muestra un texto visible con `COALESCE(columna, '(sin dato)')`. |
| Ordené por una columna y el orden «no es completo». | El clic en el encabezado solo ordena la página visible. | Usa `ORDER BY` en la consulta para ordenar todo el resultado, o aumenta **Filas por página:** a `500`. |
| El orden alfabético pone las mayúsculas o las palabras con tilde en lugares raros. | La tabla compara los textos carácter por carácter. | Ordena desde la consulta, por ejemplo `ORDER BY LOWER(nombre)`. |
| La consulta devuelve `0 filas` y creo que hay datos. | Las condiciones del `WHERE` no coinciden con ningún registro (mayúsculas, espacios, formato de fecha, conexión equivocada). | Revisa la conexión activa en la barra de estado, quita condiciones una a una y prueba con `LIKE '%texto%'`. |
| El botón **Exportar CSV...** está desactivado. | La última sentencia fue un `INSERT`/`UPDATE`/`DELETE` o terminó con error. | Ejecuta un `SELECT` correcto; el botón se activa en cuanto hay filas o encabezados que exportar. |
| No veo el menú de exportación al pulsar el botón. | El menú puede abrirse cerca de la esquina superior izquierda de la ventana. | Busca el menú en esa esquina o haz clic derecho sobre el botón. |
| Las **Queries fallidas:** suben aunque no ejecuté nada mal. | También se cuentan como fallidas: ejecutar con el editor vacío, ejecutar sin conexión y no poder abrir una conexión. | Abre la conexión antes de ejecutar y usa **Sesión → Limpiar estadísticas** para empezar una medición limpia. |
| El **Tiempo promedio (ms):** parece demasiado bajo. | Los intentos fallidos se registran con `0 ms` y bajan el promedio. | Limpia las estadísticas y ejecuta solo las consultas que quieres medir. |

**Consejos prácticos**

- Antes de medir el rendimiento de un grupo de consultas, usa **Sesión → Limpiar estadísticas**.
- Para resultados muy grandes, limita la consulta con `LIMIT` (SQLite, MySQL y PostgreSQL): todas las filas se cargan en memoria aunque solo veas una página.
- Usa alias con `AS` para que los encabezados de la tabla sean más fáciles de leer.

## Navegación del manual

- [Volver al índice del manual](../README.md)
- [← Capítulo anterior: Operaciones DML y confirmación segura](../07-operaciones-dml-y-confirmacion-segura/README.md)
- [Capítulo siguiente: Historial de consultas y favoritos →](../09-historial-y-favoritos/README.md)
