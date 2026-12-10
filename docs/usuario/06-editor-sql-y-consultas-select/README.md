# Capítulo 6. Editor SQL y consultas SELECT

## 1. Propósito y qué aprenderás en este capítulo

El editor SQL es la zona donde escribes tus consultas y las ejecutas. En este capítulo aprenderás a:

- Escribir consultas con resaltado de sintaxis.
- Ejecutar `SELECT` simples y con `JOIN` y `GROUP BY`.
- Seguir la ejecución sin que la ventana se congele.
- Leer el tiempo y el número de filas en la barra de estado.
- Entender los mensajes de error de sintaxis.

**Requisitos previos:** tener ChuspaDB abierto y una conexión abierta. Para abrirla, haz doble clic sobre ella en el árbol de conexiones de la izquierda; cuando esté activa, la barra del editor y la barra de estado muestran su nombre en lugar de `Sin conexión`.

## 2. Explicación paso a paso

### 2.1 Recorrido por la ventana

La ventana tiene tres zonas:

- **Izquierda, árbol de conexiones:** un cuadro de búsqueda, los botones `+`, `↺` y `−`, y el nodo **Conexiones**. Cada conexión aparece como un nodo `Conexion{id=...}`; al abrirla se muestra debajo el esquema `main` (en SQLite es la base de datos principal).
- **Centro:** arriba el editor SQL; abajo los resultados.
- **Derecha, Estadísticas de la sesión:** total de queries, exitosas, fallidas, tiempo promedio y máximo de filas retornadas.

En la parte inferior de la ventana está la **barra de estado**, que muestra el nombre de la conexión, el tiempo, el número de filas y un mensaje.

![Editor SQL con una consulta SELECT coloreada y la tabla de resultados debajo](./captura-01-editor-resultados.png)

*Captura 1. En la barra del editor están los botones **Ejecutar (Ctrl+Enter)** y **Limpiar**, junto al nombre de la conexión activa (`Tienda QA`). Debajo, la consulta con las palabras clave en azul y negrita. Más abajo, la barra de resultados con `4 filas (60 ms)` y el botón **Exportar CSV...**, y la tabla con las columnas `nombre`, `pedidos` y `total`.*

### 2.2 Escribir una consulta

1. Haz clic dentro del área blanca del editor.
2. Escribe tu consulta. Mientras escribes, ChuspaDB resalta:
   - las **palabras clave** de SQL (`SELECT`, `FROM`, `JOIN`, `GROUP BY`, `ORDER BY`, etc.) en azul y negrita;
   - los **textos entre comillas simples**, como `'Oruro'`, en verde;
   - los **comentarios** que empiezan con `--`, en gris cursiva.
3. Nombres de tablas y columnas, y funciones como `COUNT` o `SUM`, se muestran sin resaltar.

### 2.3 Ejecutar la consulta

1. Pulsa **Ejecutar (Ctrl+Enter)** o presiona **Ctrl+Enter** dentro del editor.
2. Si el editor está vacío, no pasa nada.
3. Si no hay una conexión abierta, aparece un diálogo **Sin conexión**. Abre una conexión y repite.
4. Si la sentencia modifica datos (`INSERT`, `UPDATE`, `DELETE`, etc.), ChuspaDB pide una confirmación antes de ejecutarla. Eso se explica en el [capítulo 7](../07-operaciones-dml-y-confirmacion-segura/README.md).

### 2.4 Ejecución sin congelar la ventana

Mientras la consulta corre:

- Aparece un **indicador circular** en la barra del editor.
- El botón **Ejecutar** queda deshabilitado, para que no lances dos consultas a la vez.
- La ventana sigue respondiendo.

Al terminar, el indicador desaparece y el botón **Ejecutar** se habilita de nuevo.

> **Cancelar una consulta larga:** en esta versión de ChuspaDB no hay un botón ni un atajo para cancelar una consulta en curso. Si necesitas ejecutar consultas pesadas, usa `LIMIT` o filtros con `WHERE` para reducir el resultado.

### 2.5 Leer la barra de estado y las estadísticas

![Ventana de ChuspaDB tras ejecutar la consulta, con la barra de estado inferior mostrando conexión, tiempo y filas](./captura-02-barra-estado.png)

*Captura 2. Tras ejecutar el `SELECT`, la barra de estado inferior muestra, de izquierda a derecha, el nombre de la conexión (`Tienda QA`), el tiempo que tardó la consulta (`60 ms`) y el número de filas (`4 filas`). El mensaje queda vacío cuando todo sale bien. A la derecha, el panel de estadísticas cuenta 1 query, 1 exitosa, 0 fallidas, `60 ms` de promedio y un máximo de 4 filas.*

En la barra de resultados, sobre la tabla, también aparece un resumen como `4 filas (60 ms)`. Si todavía no has ejecutado nada, esa barra dice `Listo` y la tabla muestra `No columns in table`.

### 2.6 Leer los resultados

Los resultados aparecen en una tabla debajo del editor, con una columna por cada campo que pediste. Con el botón **Exportar CSV...** puedes guardar el resultado en un archivo.

### 2.7 Leer errores de sintaxis

![Error de sintaxis SQL en la barra de estado tras escribir FORM en lugar de FROM](./captura-03-error-sintaxis.png)

*Captura 3. Se ejecutó `SELECT nombre FORM clientes;`. La barra de estado muestra el mensaje `[SQLITE_ERROR] SQL error or missing database (near "clientes": syntax error)`. La tabla de resultados queda vacía (`No columns in table`) y en las estadísticas sube `Queries fallidas` a 1.*

Cuando la consulta tiene un error, no aparece ninguna tabla y el mensaje del motor de base de datos se muestra en la barra de estado. Busca la palabra que aparece después de `near`: el error está en esa palabra **o justo antes**. En el ejemplo, `FORM` se interpreta como un alias de `nombre`, así que el motor se queja de la palabra siguiente, `clientes`. Al corregir `FORM` por `FROM`, la consulta funciona.

La barra de estado puede conservar el tiempo y las filas de la consulta anterior; fíjate solo en el mensaje.

## 3. Ejemplos completos

Los ejemplos usan una base de datos de una tienda (`tienda.db`) con las tablas `clientes`, `productos` y `pedidos`, abierta con una conexión llamada `Tienda QA`.

### Ejemplo 1: SELECT simple

**Datos de entrada:** conexión `Tienda QA` abierta.

1. Haz clic en el editor y escribe:

   ```sql
   SELECT nombre, ciudad FROM clientes ORDER BY id_cliente;
   ```

2. Pulsa **Ejecutar (Ctrl+Enter)**.

**Resultado esperados:** una tabla con 2 columnas (`nombre`, `ciudad`) y 4 filas:

| nombre | ciudad |
|---|---|
| José Pérez Núñez | Oruro |
| María Ángeles Quispe | La Paz |
| Ñusta Condori | Cochabamba |
| Cooperativa El Cóndor | Potosí |

La barra de resultados muestra `4 filas` seguido del tiempo en ms (varía según el equipo).

### Ejemplo 2: JOIN con GROUP BY

**Datos de entrada:** conexión `Tienda QA` abierta.

1. Pulsa **Limpiar**.
2. Escribe:

   ```sql
   SELECT c.nombre, COUNT(p.id_pedido) AS pedidos, SUM(p.total) AS total
   FROM clientes c
   JOIN pedidos p ON p.id_cliente = c.id_cliente
   GROUP BY c.nombre
   ORDER BY total DESC;
   ```

3. Pulsa **Ejecutar (Ctrl+Enter)**.

**Resultado obtenido:** 4 filas, con `4 filas (60 ms)` en la barra de resultados (el tiempo varía):

| nombre | pedidos | total |
|---|---|---|
| Cooperativa El Cóndor | 1 | 455.0 |
| José Pérez Núñez | 2 | 151.0 |
| Ñusta Condori | 1 | 56.25 |
| María Ángeles Quispe | 1 | 32.9 |

## 4. Errores frecuentes y consejos prácticos

| Problema | Qué ves | Cómo resolverlo |
|---|---|---|
| Palabra clave mal escrita (`FORM` en vez de `FROM`) | Mensaje `near "..."` en la barra de estado y sin tabla de resultados | Revisa la palabra que aparece después de `near` y la anterior. Corrige y ejecuta de nuevo. |
| Ejecutar sin conexión abierta | Diálogo **Sin conexión** | Haz doble clic sobre la conexión en el árbol y repite. |
| Presionar **Ejecutar** con el editor vacío | No pasa nada | Escribe una consulta antes de ejecutar. |
| Consulta con demasiadas filas | La tabla tarda en aparecer y el botón **Ejecutar** queda deshabilitado un rato | Agrega `LIMIT 100` o un `WHERE`. No hay botón de cancelar en esta versión. |
| Nombre de tabla o columna incorrecto | Mensaje de error en la barra de estado que indica que la tabla o la columna no existe | Revisa los nombres con el script con el que creaste la base de datos. |
| Terminar la consulta con `;` | Sin problema | El punto y coma final es opcional. |

**Consejos:** escribe una consulta a la vez, usa `LIMIT` al explorar tablas grandes y comenta una línea con `--` para desactivarla sin borrarla.

## 5. Navegación del manual

- [Índice del manual](../README.md)
- [Capítulo anterior: Explorador de esquemas y tablas](../05-explorador-de-esquemas-y-tablas/README.md)
- [Capítulo siguiente: Operaciones DML y confirmación segura](../07-operaciones-dml-y-confirmacion-segura/README.md)
