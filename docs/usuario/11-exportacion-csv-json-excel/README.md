# 11. Exportación de resultados a CSV, JSON y Excel

> Aprende a guardar el resultado de una consulta en un archivo CSV, JSON o Excel (`.xlsx`) y a comprobar que el archivo quedó bien.

## Propósito y qué aprenderás en este capítulo

Cuando una consulta `SELECT` te devuelve la información que necesitas, puedes guardarla en un archivo para abrirla en una hoja de cálculo, enviarla a otra persona o usarla en otro programa. ChuspaDB exporta el resultado en tres formatos. En este capítulo aprenderás a:

- Encontrar el botón de exportación y su menú.
- Guardar el resultado como CSV, JSON o Excel usando el diálogo **Guardar como**.
- Elegir el formato más adecuado según lo que vas a hacer con el archivo.
- Entender cómo se guardan las tildes, la ñ, las comas dentro de un texto y los valores `NULL`.
- Comprobar que el archivo generado tiene los datos correctos.

**Requisitos previos**

- Tener ChuspaDB abierto ([capítulo 1](../01-instalacion-y-modo-portable/README.md)) y conocer las zonas de la ventana ([capítulo 2](../02-interfaz-principal-y-paneles/README.md)).
- Tener una conexión abierta a una base SQLite con las tablas `productos` y `clientes` del archivo `examples/datos-prueba.sql` del proyecto; consulta el [capítulo 3](../03-gestion-de-conexiones-sqlite/README.md).
- Saber ejecutar una consulta `SELECT` y leer el visor de resultados ([capítulos 6](../06-editor-sql-y-consultas-select/README.md) y [8](../08-visor-de-resultados-y-estadisticas/README.md)).
- Para el ejemplo 2, un programa de hoja de cálculo que abra archivos `.xlsx`, como Microsoft Excel o LibreOffice Calc.

## Explicación detallada paso a paso

### 1. Ubicar el botón de exportación

El botón está en la barra superior del visor de resultados, a la derecha de la línea de estado. Aunque su texto dice **Exportar CSV...**, el botón sirve para los tres formatos: al pulsarlo se abre un menú con tres opciones.

| Opción del menú | Archivo que se genera | Tipo que muestra el diálogo |
| --- | --- | --- |
| **Exportar a CSV...** | Texto separado por comas | `CSV (*.csv)` |
| **Exportar a JSON...** | Texto en formato JSON | `JSON (*.json)` |
| **Exportar a Excel...** | Libro de Excel | `Excel (*.xlsx)` |

El botón solo está activo cuando el último resultado es de una consulta `SELECT`, aunque no haya devuelto filas. Después de un `INSERT`, `UPDATE`, `DELETE` o de una sentencia con error, aparece desactivado (en gris): no hay ninguna tabla que exportar.

### 2. Exportar paso a paso

1. Ejecuta una consulta `SELECT` con `Ctrl` + `Enter` o con el botón **Ejecutar (Ctrl+Enter)**. Espera a que la línea de estado muestre `N filas (T ms)`.
2. Pulsa **Exportar CSV...**. Se abre el menú de exportación.
   - **Importante:** el menú no aparece junto al botón, sino en la **esquina superior izquierda de la ventana**, encima del menú **Archivo**. Si no lo ves, mira en esa esquina.
3. Elige **Exportar a CSV...**, **Exportar a JSON...** o **Exportar a Excel...**.
4. Se abre el diálogo **Guardar como** de Windows. Ten en cuenta que:
   - Se abre en **Este equipo**, no en la última carpeta que usaste. Cada exportación empieza de nuevo ahí.
   - El campo **Nombre de archivo:** aparece vacío; ChuspaDB no propone ningún nombre.
   - En **Tipo:** solo aparece el formato que elegiste en el menú.
5. Ve a la carpeta donde quieres guardar el archivo. También puedes escribir la ruta completa de la carpeta en **Nombre de archivo:** y pulsar `Enter`: el diálogo se mueve a esa carpeta.
6. Escribe el nombre del archivo, por ejemplo `productos`. No hace falta escribir la extensión: se agrega sola (`productos.csv`, `productos.json` o `productos.xlsx`).
7. Pulsa **Guardar**.

ChuspaDB **no muestra ningún mensaje** cuando la exportación termina bien: el diálogo se cierra y vuelves a la ventana principal. Durante una exportación a JSON o a Excel, la línea de estado muestra por un momento `Exportando resultado a JSON...` o `Exportando resultado a Excel...` y el botón se desactiva hasta que termina; con resultados pequeños, el mensaje dura tan poco que puede no llegar a verse. Para confirmar que todo salió bien, abre el archivo (consulta el paso 5 de esta sección).

Si pulsas **Cancelar** en el diálogo, no se crea ningún archivo y no aparece ningún mensaje.

Si algo falla al guardar, aparece una ventana de error con el título **Error exportando**, el encabezado **No se pudo exportar CSV** (o **JSON**, o **Excel**) y la causa del problema.

**Se exportan todas las filas.** Aunque el visor muestre el resultado en páginas de 50, 100 o 500 filas, el archivo contiene **todas** las filas de la consulta, no solo la página visible. En cambio, el orden que aplicas con clic en los encabezados de columna **no** se exporta: las filas se guardan en el orden que devolvió la consulta. Si quieres un orden concreto en el archivo, usa `ORDER BY` en la consulta.

### 3. Diferencias prácticas entre CSV, JSON y Excel

| Característica | CSV | JSON | Excel (`.xlsx`) |
| --- | --- | --- | --- |
| Qué es | Texto plano, una línea por fila. | Texto con una lista de objetos `{ }`, uno por fila. | Libro de hoja de cálculo. |
| Primera parte del archivo | Una línea con los nombres de las columnas. | Cada valor lleva el nombre de su columna. | La fila 1 de la hoja tiene los nombres de las columnas. |
| Separador | Coma (`,`). | No aplica. | No aplica (una columna por celda). |
| Números | Tal como están, con punto decimal: `45.5`. | Sin comillas: `45.5`. | Como número: puedes sumarlos o hacer fórmulas. |
| Textos | Tal como están; entre comillas solo si contienen coma, comillas o un salto de línea. | Siempre entre comillas: `"Teclado Mecanico"`. | Como texto. |
| Fechas guardadas como texto (SQLite) | Tal como están: `2026-01-15`. | Como texto: `"2026-01-15"`. | Como texto, no como fecha de Excel. |
| Valor `NULL` | Nada entre las dos comas: `6,"José Ñuñez, Jr.",,2026-05-10`. | La palabra `null`, sin comillas. | Celda vacía. |
| Para qué te conviene | Pasar datos a otro sistema, a un script o a otra base de datos. | Usar los datos en una aplicación web o un programa. | Revisar, filtrar o presentar los datos a otra persona. |
| Abrir con | Bloc de notas, un editor de código o Excel con **Datos → Desde texto/CSV**. | Bloc de notas, un editor de código o el navegador. | Excel o LibreOffice Calc. |

El archivo Excel tiene una sola hoja llamada **Resultado**. El ancho de cada columna se ajusta al contenido al exportar, pero algunos textos pueden verse cortados en el borde de la celda; haz doble clic en el borde derecho del encabezado de la columna para ensancharla. Una hoja de Excel admite como máximo 1 048 575 filas de datos además del encabezado; si el resultado tiene más, la exportación a Excel muestra un error y no crea el archivo.

### 4. Tildes, ñ y valores `NULL`

- **Tildes y ñ:** los tres formatos guardan los textos con la codificación **UTF-8**, así que `José`, `Ñuñez` o `Pérez` se guardan sin cambios. Si al abrir un archivo ves caracteres extraños como `JosÃ©` o `Ã‘`, el archivo está bien: es el programa con el que lo abriste el que no lo está leyendo como UTF-8. El CSV y el JSON se guardan **sin BOM** (la marca inicial que algunos programas usan para reconocer UTF-8), por eso Excel se equivoca cuando abres el CSV con doble clic. Consulta la sección de errores frecuentes.
- **`NULL`:** en el visor un `NULL` se ve como una celda en blanco ([capítulo 8](../08-visor-de-resultados-y-estadisticas/README.md)). Al exportar sucede lo mismo: en CSV queda un campo vacío, en JSON aparece `null` y en Excel queda una celda vacía. En CSV y en Excel **no se puede distinguir** un `NULL` de un texto vacío (`''`). Si necesitas esa diferencia, exporta a JSON o reemplaza el `NULL` en la consulta, por ejemplo con `COALESCE(email, '(sin email)')`.
- **Comas y comillas dentro de un texto (CSV):** si un valor contiene una coma, comillas dobles o un salto de línea, se escribe entre comillas dobles, y las comillas que ya tenía se duplican. Por ejemplo, `José Ñuñez, Jr.` se guarda como `"José Ñuñez, Jr."`. Así, la coma del nombre no se confunde con el separador de columnas.

### 5. Verificar el archivo resultante

Después de exportar, comprueba siempre el archivo:

1. Abre la carpeta donde lo guardaste y confirma que el archivo existe con la extensión correcta.
2. Ábrelo con un programa adecuado:
   - **CSV o JSON:** haz clic derecho sobre el archivo, elige **Abrir con** y luego **Bloc de notas**. En la barra inferior del Bloc de notas debe decir `UTF-8`.
   - **Excel:** ábrelo con doble clic.
3. Comprueba que:
   - El número de filas coincide con el que mostraba la línea de estado de ChuspaDB (`N filas`). En CSV hay una línea más, la de los encabezados; en Excel, los datos empiezan en la fila 2.
   - Los nombres de las columnas son los mismos que en el visor, incluidos los alias que usaste con `AS`.
   - Las tildes y la ñ se ven bien.
   - Las celdas vacías corresponden a valores `NULL` (o a textos vacíos).

## Ejemplos completos de principio a fin

Los ejemplos se hicieron en Windows 11 con la conexión SQLite **Tienda**, creada sobre la base de `examples/datos-prueba.sql`. Los archivos se guardaron en la carpeta `Documentos\chuspadb-ejemplos`. Los tiempos en milisegundos dependen de tu equipo.

### Ejemplo 1: exportar la lista de productos a CSV y a JSON

**Datos de entrada:** la tabla `productos`, con 5 filas, tal como la crea `examples/datos-prueba.sql`.

1. En el editor SQL, escribe y ejecuta con `Ctrl` + `Enter`:

   ```sql
   SELECT * FROM productos ORDER BY id;
   ```

   La línea de estado indica `5 filas` y el botón **Exportar CSV...** se activa.

2. Pulsa **Exportar CSV...** y, en el menú que aparece en la esquina superior izquierda de la ventana, elige **Exportar a CSV...**.
3. En el diálogo **Guardar como**, escribe en **Nombre de archivo:** la ruta de tu carpeta (por ejemplo `C:\Users\TU-USUARIO\Documents\chuspadb-ejemplos`) y pulsa `Enter` para ir a ella. Luego escribe `productos`.

   ![Diálogo Guardar como de Windows abierto sobre la ventana de ChuspaDB; la carpeta actual es chuspadb-ejemplos, el campo Nombre de archivo contiene productos y el campo Tipo muestra CSV (*.csv); detrás se ve la tabla de resultados con los cinco productos y el panel de estadísticas](./captura-01-dialogo-guardar-csv.png)

   En la captura se ve:

   - El diálogo **Guardar como** con la carpeta `chuspadb-ejemplos` abierta (en la ruta de la parte superior aparece abreviada como `Doc... › chusp...`). Como la carpeta todavía no tiene ningún archivo CSV, la lista dice «Ningún elemento coincide con el criterio de búsqueda».
   - **Nombre de archivo:** `productos`, sin extensión.
   - **Tipo:** `CSV (*.csv)`, la única opción disponible para esta exportación.
   - Los botones **Guardar** y **Cancelar**.
   - Detrás del diálogo, la ventana de ChuspaDB con la tabla de resultados (`id`, `nombre`, `precio`, `stock` y las 5 filas) y el panel **Estadísticas de la sesión** con 1 consulta exitosa y **Máximo de filas retornadas:** `5`.

4. Pulsa **Guardar**. El diálogo se cierra sin mostrar ningún mensaje y se crea `productos.csv`.
5. Pulsa otra vez **Exportar CSV...**, elige **Exportar a JSON...** y guarda el archivo como `productos` en la misma carpeta. Recuerda que el diálogo vuelve a abrirse en **Este equipo**.
6. **Resultado obtenido:** en la carpeta aparecen `productos.csv` (166 bytes) y `productos.json` (471 bytes). Abre `productos.csv` con el Bloc de notas:

   ![Archivo productos.csv abierto en el Bloc de notas; la primera línea es id,nombre,precio,stock y debajo hay cinco líneas con los productos separados por comas; la barra inferior indica 166 caracteres, Unix (LF) y UTF-8](./captura-02-archivo-csv-generado.png)

   En la captura se ve el contenido exacto del archivo:

   ```text
   id,nombre,precio,stock
   1,Teclado Mecanico,45.5,12
   2,Mouse Inalambrico,18.99,25
   3,Monitor 24 Pulgadas,149.9,7
   4,Memoria USB 64GB,9.75,40
   5,Laptop Ultraligera,899.99,3
   ```

   - La primera línea tiene los nombres de las columnas y cada línea siguiente es una fila.
   - Los precios usan **punto** decimal (`45.5`), igual que en el visor.
   - Ningún valor lleva comillas, porque ninguno contiene comas.
   - La barra inferior del Bloc de notas indica `166 caracteres`, `Unix (LF)` (cada línea termina con un salto de línea de tipo LF) y `UTF-8`.

7. Abre ahora `productos.json` con el Bloc de notas:

   ![Archivo productos.json abierto en el Bloc de notas; muestra una lista entre corchetes con un objeto por producto, cada uno con las claves id, nombre, precio y stock; los textos van entre comillas y los números sin comillas; la barra inferior indica 471 caracteres, Unix (LF) y UTF-8](./captura-03-archivo-json-generado.png)

   En la captura se ve que el archivo es una lista entre corchetes `[ ]` con un objeto `{ }` por cada producto. El primero es:

   ```json
   {
     "id": 1,
     "nombre": "Teclado Mecanico",
     "precio": 45.5,
     "stock": 12
   }
   ```

   - Cada valor va acompañado del nombre de su columna.
   - Los textos van entre comillas y los números (`1`, `45.5`, `12`) sin comillas.
   - El archivo usa una sangría de 2 espacios por nivel. Los 5 productos aparecen en el mismo orden que en el visor; en la captura se ven los cuatro primeros, y el quinto está más abajo en el archivo.

### Ejemplo 2: exportar clientes con tildes, una coma en el nombre y un `NULL` a Excel

**Datos de entrada:** la tabla `clientes` de `examples/datos-prueba.sql` (5 filas), a la que se agrega un cliente con tilde y ñ en el nombre, una coma dentro del nombre y sin email.

1. Pulsa **Limpiar**, escribe y ejecuta:

   ```sql
   INSERT INTO clientes (id, nombre, email, fecha_registro)
   VALUES (6, 'José Ñuñez, Jr.', NULL, '2026-05-10');
   ```

   La línea de estado indica `1 filas afectadas` y el botón **Exportar CSV...** queda **desactivado**, porque un `INSERT` no devuelve una tabla.

2. Pulsa **Limpiar**, escribe y ejecuta:

   ```sql
   SELECT * FROM clientes ORDER BY id;
   ```

   La línea de estado indica `6 filas` y el botón vuelve a activarse. En el visor, la fila 6 muestra `José Ñuñez, Jr.` y la celda de `email` en blanco.

3. Pulsa **Exportar CSV...**, elige **Exportar a Excel...**, ve a tu carpeta, escribe `clientes` y pulsa **Guardar**. Se crea `clientes.xlsx`.
4. Repite el paso 3 eligiendo **Exportar a CSV...**, para comparar los dos formatos. Se crea `clientes.csv`.
5. **Resultado obtenido en Excel:** abre `clientes.xlsx` con doble clic y selecciona la celda **B7**.

   ![Archivo clientes.xlsx abierto en Microsoft Excel; la hoja se llama Resultado; la fila 1 tiene los encabezados id, nombre, email y fecha_registro y las filas 2 a 7 tienen los seis clientes; la celda B7 está seleccionada y la barra de fórmulas muestra José Ñuñez, Jr.; la celda C7, del email, está vacía](./captura-04-archivo-excel-abierto.png)

   En la captura se ve:

   - La única hoja del libro, llamada **Resultado**, en la pestaña inferior.
   - La fila 1 con los encabezados `id`, `nombre`, `email` y `fecha_registro`, y las filas 2 a 7 con los seis clientes.
   - La celda **B7** seleccionada: la barra de fórmulas muestra `José Ñuñez, Jr.` con la tilde, la ñ y la coma correctas, todo en una sola celda.
   - La celda **C7** (el email del cliente 6) **vacía**, porque el valor era `NULL`.
   - La columna `id` alineada a la derecha, porque se guardó como número; las fechas de `fecha_registro`, alineadas a la izquierda, porque en SQLite son texto.
   - Algunos textos, como `Carlos Mendoza` y los emails, se ven cortados en el borde de la celda: haz doble clic en el borde derecho del encabezado de la columna para ensancharla.

6. **Resultado obtenido en CSV:** abre `clientes.csv` con el Bloc de notas. La última línea es:

   ```text
   6,"José Ñuñez, Jr.",,2026-05-10
   ```

   - El nombre va entre comillas porque contiene una coma.
   - Las dos comas seguidas (`,,`) indican que el email está vacío (`NULL`).
   - Las tildes y la ñ se ven bien, porque el Bloc de notas lee el archivo como `UTF-8`.

## Errores frecuentes y consejos prácticos

| Problema | Por qué ocurre | Cómo resolverlo |
| --- | --- | --- |
| Pulso **Exportar CSV...** y no veo el menú. | El menú se abre en la esquina superior izquierda de la ventana, no junto al botón. | Busca el menú en esa esquina, encima de **Archivo**, o haz clic derecho sobre el botón. |
| El botón **Exportar CSV...** está desactivado. | La última sentencia fue un `INSERT`, `UPDATE` o `DELETE`, o terminó con un error. | Ejecuta un `SELECT` correcto; el botón se activa en cuanto hay un resultado. |
| Al abrir el CSV con doble clic en Excel, todo aparece en la columna A y las tildes se ven como `JosÃ©` o `Ã‘uÃ±ez`. | El archivo está bien, pero Excel lo abre con la codificación y el separador de tu configuración regional, no como UTF-8 separado por comas. | En Excel, abre un libro en blanco, ve a **Datos → Desde texto/CSV**, elige el archivo, selecciona el origen `65001: Unicode (UTF-8)` y el delimitador **Coma**, y pulsa **Cargar**. Si solo quieres ver los datos en Excel, exporta directamente a **Excel**. |
| El diálogo **Guardar como** no se abre en la carpeta que usé antes. | ChuspaDB abre el diálogo siempre en **Este equipo**. | Escribe la ruta completa de la carpeta en **Nombre de archivo:** y pulsa `Enter`, o agrega la carpeta a **Acceso rápido** en el Explorador de archivos. |
| Exporté y no apareció ningún mensaje; no sé si funcionó. | ChuspaDB solo muestra un mensaje cuando hay un error. | Abre la carpeta y revisa el archivo como se explica en el paso 5 de la explicación paso a paso. |
| El archivo tiene menos filas de las que esperaba, o en otro orden. | La consulta tenía un `LIMIT` o un `WHERE`, o esperabas el orden que aplicaste con clic en los encabezados. | Se exportan todas las filas del resultado en el orden de la consulta: quita el `LIMIT` y usa `ORDER BY` en la consulta. |
| En el CSV o en Excel no distingo un `NULL` de un texto vacío. | Ambos se exportan como un campo o una celda vacía. | Exporta a JSON, donde el `NULL` aparece como `null`, o reemplázalo en la consulta con `COALESCE(columna, '(sin dato)')`. |
| Aparece la ventana **Error exportando** con **No se pudo exportar CSV**, **JSON** o **Excel**. | El archivo que elegiste está abierto en otro programa (por ejemplo, en Excel), es de solo lectura, o no tienes permiso para escribir en esa carpeta. La causa exacta aparece en el texto de la ventana de error. | Cierra el archivo en el otro programa, elige una carpeta en la que tengas permiso de escritura (por ejemplo, **Documentos**) y vuelve a exportar. |

**Consejos prácticos**

- Usa alias con `AS` en la consulta para que los encabezados del archivo sean claros, por ejemplo `SELECT nombre AS producto, precio AS precio_bs FROM productos;`.
- Si eliges un archivo que ya existe, al confirmar se reemplaza por completo. Para no perder exportaciones anteriores, agrega la fecha al nombre, por ejemplo `clientes-2026-12-16`.
- Para resultados muy grandes, prefiere CSV: es el formato más liviano y cualquier programa puede leerlo.
- Revisa siempre el archivo antes de enviarlo, sobre todo las tildes y las celdas vacías.

## Navegación del manual

- [Volver al índice del manual](../README.md)
- [← Capítulo anterior: Generadores SQL y CREATE TABLE](../10-generadores-sql-y-create-table/README.md)
- [Capítulo siguiente: Importación de datos desde CSV y JSON →](../12-importacion-csv-json/README.md)
