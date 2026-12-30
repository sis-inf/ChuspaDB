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
- Tener una conexión abierta a una base SQLite con las tablas `productos` y `clientes` del archivo `examples/datos-prueba.sql` del proyecto; consulta el [capítulo 3](../03-gestion-de-conexiones-sqlite/README.md).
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

Si la ventana es estrecha, la barra superior del visor se recoge: sus elementos dejan de verse y a la derecha solo queda el botón `»`. Haz clic en `»` para ver los elementos ocultos, o maximiza la ventana para verlos siempre. Así aparece la barra en las capturas de este capítulo.

### 2. Ejecutar una consulta y leer la tabla

1. Escribe tu consulta en el editor SQL.
2. Pulsa **Ejecutar (Ctrl+Enter)** o la combinación `Ctrl` + `Enter`.
3. Cuando la consulta termina, la tabla se llena así:
   - Cada **columna** lleva como título el nombre de la columna devuelta por la consulta. Si usas un alias (`AS precio_final`), verás el alias.
   - Cada **fila** es un registro devuelto por la base de datos, en el orden en que la base de datos lo entregó.
4. La línea de estado muestra cuántas filas se obtuvieron y cuánto tardó la consulta, con el formato `N filas (T ms)`: `N` es el número de filas y `T` el tiempo en milisegundos.

La barra de estado de la parte inferior de la ventana también refleja el tiempo y el número de filas de la última ejecución.

**Según el tipo de sentencia, el visor se comporta de forma distinta:**

| Sentencia que ejecutas | Qué muestra la tabla | Qué dice la línea de estado | Botón Exportar |
| --- | --- | --- | --- |
| `SELECT` con resultados | Columnas y filas | `N filas (T ms)` | Activo |
| `SELECT` sin resultados | Los encabezados de columna y el mensaje «Tabla sin contenido» | `0 filas (T ms)` | Activo |
| `INSERT`, `UPDATE`, `DELETE`, `CREATE`, etc. | La tabla queda vacía, sin columnas, con el mensaje «Tabla sin columnas» | `N filas afectadas (T ms)` | Desactivado |
| Una sentencia con error | La tabla queda vacía, con el mensaje «Tabla sin columnas» | El mensaje de error | Desactivado |

Los mensajes «Tabla sin contenido» y «Tabla sin columnas» son los que muestra un sistema en español; con otro idioma, el texto cambia.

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

- La tabla muestra **los encabezados de las columnas**, sin filas, con el mensaje «Tabla sin contenido» en el centro.
- La línea de estado dice `0 filas (T ms)`.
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

Los ejemplos forman una sola sesión: abre ChuspaDB, conéctate a tu base SQLite y ejecútalos seguidos, sin limpiar las estadísticas. Las capturas se tomaron así, con la ventana sin maximizar, por eso la barra superior del visor aparece recogida en el botón `»`. Los tiempos dependen de tu equipo, así que tus milisegundos pueden ser distintos.

### Ejemplo 1: encontrar clientes con datos incompletos (valores `NULL`)

**Datos de entrada:** la tabla `clientes`, creada vacía con la sentencia `CREATE TABLE clientes` de `examples/datos-prueba.sql`. Las estadísticas empiezan en `0` porque la aplicación se acaba de abrir.

1. En el editor SQL, escribe y ejecuta con `Ctrl` + `Enter`:

   ```sql
   INSERT INTO clientes (id, nombre, email, fecha_registro)
   VALUES (6, 'Jorge Quispe', NULL, NULL);
   ```

   La tabla queda vacía, con el mensaje «Tabla sin columnas», y la línea de estado indica `1 filas afectadas`.

2. Borra el editor y ejecuta:

   ```sql
   SELECT * FROM clientes ORDER BY id;
   ```

3. Haz clic en el encabezado `nombre` para ordenar por esa columna.

4. **Resultado obtenido:** la tabla tiene las columnas `id`, `nombre`, `email` y `fecha_registro` y una sola fila, la de `Jorge Quispe`. Sus celdas de `email` y `fecha_registro` aparecen **en blanco**, porque contienen `NULL`.

   ![Ventana de ChuspaDB con la consulta SELECT * FROM clientes ORDER BY id en el editor; la tabla de resultados muestra una fila con id 6 y nombre Jorge Quispe, y las celdas de email y fecha_registro están en blanco porque contienen NULL; a la derecha, el panel de estadísticas indica 2 queries, 2 exitosas, 0 fallidas, 6 ms de promedio y máximo de 1 fila](./captura-01-tabla-con-valores-null.png)

   En la captura se ve:

   - En el editor, la consulta `SELECT * FROM clientes ORDER BY id;`.
   - En la tabla, la fila `6 | Jorge Quispe` seleccionada, con las celdas de `email` y `fecha_registro` vacías. El encabezado `nombre` muestra la flecha de ordenamiento.
   - La barra superior del visor recogida en el botón `»`.
   - En el panel **Estadísticas de la sesión**: **Total de queries:** `2` (el `INSERT` y el `SELECT`), **Queries exitosas:** `2`, **Queries fallidas:** `0`, **Tiempo promedio (ms):** `6 ms` y **Máximo de filas retornadas:** `1`, porque el `INSERT` afectó 1 fila y el `SELECT` devolvió 1 fila.

5. Para confirmar que esas celdas son `NULL` y no texto vacío, ejecuta:

   ```sql
   SELECT id, nombre, IFNULL(email, '(sin email)') AS email
   FROM clientes
   WHERE email IS NULL;
   ```

   **Resultado:** la línea de estado indica `1 filas` y la tabla muestra `6 | Jorge Quispe | (sin email)`.

### Ejemplo 2: una búsqueda sin resultados, un error y su efecto en las estadísticas

**Datos de entrada:** la tabla `productos` de `examples/datos-prueba.sql`, en la misma sesión del ejemplo 1.

1. Ejecuta una búsqueda que no encuentra nada:

   ```sql
   SELECT * FROM productos WHERE precio > 1000;
   ```

2. **Resultado obtenido:** la tabla muestra solo los encabezados `id`, `nombre`, `precio` y `stock`, sin filas, con el mensaje «Tabla sin contenido» en el centro. La línea de estado indica `0 filas`. No hay ningún mensaje de error: la consulta es correcta y cuenta como exitosa.

   ![Ventana de ChuspaDB con la consulta SELECT * FROM productos WHERE precio > 1000 en el editor; la tabla muestra los encabezados id, nombre, precio y stock con el mensaje Tabla sin contenido; el panel de estadísticas indica 4 queries, 4 exitosas, 0 fallidas, 1 ms de promedio y máximo de 1 fila](./captura-02-consulta-sin-filas.png)

   En la captura se ve la consulta en el editor, la tabla con sus cuatro encabezados y el mensaje «Tabla sin contenido». El panel de estadísticas indica **Total de queries:** `4`, **Queries exitosas:** `4`, **Queries fallidas:** `0`, **Tiempo promedio (ms):** `1 ms` y **Máximo de filas retornadas:** `1`. Antes de esta búsqueda, en la sesión de la captura ya se habían ejecutado tres consultas correctas (las del ejemplo 1 y una consulta de comprobación), y ninguna devolvió más de 1 fila.

3. Ejecuta una consulta con un error intencional (el nombre de la tabla está mal escrito, le falta la «s»):

   ```sql
   SELECT * FROM producto;
   ```

4. **Resultado obtenido:** SQLite responde que la tabla `producto` no existe. La línea de estado muestra ese mensaje de error, y la tabla queda vacía, sin columnas, con el mensaje «Tabla sin columnas».

   ![Ventana de ChuspaDB después de ejecutar la consulta errónea SELECT * FROM producto; la tabla de resultados está vacía con el mensaje Tabla sin columnas; el panel de estadísticas indica 5 queries, 4 exitosas, 1 fallida, 1 ms de promedio y máximo de 1 fila](./captura-03-panel-estadisticas.png)

   En la captura se ve la consulta `SELECT * FROM producto;` en el editor, la tabla vacía con el mensaje «Tabla sin columnas» y el panel **Estadísticas de la sesión** con estos valores:

   | Métrica | Valor en la captura | Por qué |
   | --- | --- | --- |
   | Total de queries: | `5` | Todas las ejecuciones de la sesión, correctas y fallidas. |
   | Queries exitosas: | `4` | Las cuatro de la captura anterior. |
   | Queries fallidas: | `1` | El `SELECT` sobre la tabla inexistente `producto`. |
   | Tiempo promedio (ms): | `1 ms` | Se queda en `1 ms`: la consulta fallida cuenta como `0 ms` (no suma tiempo, pero sí aumenta el total de 4 a 5), y como el promedio se redondea hacia abajo a un entero, el valor mostrado no cambia. |
   | Máximo de filas retornadas: | `1` | Ninguna ejecución de la sesión devolvió ni afectó más de 1 fila. |

   Para empezar una medición desde cero, usa **Sesión → Limpiar estadísticas** antes de ejecutar tus consultas.

## Errores frecuentes y consejos prácticos

| Problema | Por qué ocurre | Cómo resolverlo |
| --- | --- | --- |
| No sé si una celda vacía es `NULL` o un texto vacío. | El visor muestra ambos como una celda en blanco. | Filtra con `WHERE columna IS NULL` o muestra un texto visible con `COALESCE(columna, '(sin dato)')`. |
| Ordené por una columna y el orden «no es completo». | El clic en el encabezado solo ordena la página visible. | Usa `ORDER BY` en la consulta para ordenar todo el resultado, o aumenta **Filas por página:** a `500`. |
| El orden alfabético pone las mayúsculas o las palabras con tilde en lugares raros. | La tabla compara los textos carácter por carácter. | Ordena desde la consulta, por ejemplo `ORDER BY LOWER(nombre)`. |
| La consulta devuelve `0 filas` y creo que hay datos. | Las condiciones del `WHERE` no coinciden con ningún registro (mayúsculas, espacios, formato de fecha, conexión equivocada). | Revisa la conexión activa en la barra de estado, quita condiciones una a una y prueba con `LIKE '%texto%'`. |
| No veo la línea de estado, el botón **Exportar CSV...** ni la paginación. | La ventana es estrecha y la barra superior del visor se recogió en el botón `»`. | Haz clic en `»` o maximiza la ventana. |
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
