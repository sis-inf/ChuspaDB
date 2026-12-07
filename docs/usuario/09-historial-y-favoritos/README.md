# Capítulo 09 — Historial de consultas y favoritos

## Propósito y qué aprenderás en este capítulo

ChuspaDB recuerda las consultas que ejecutas (historial) y te permite guardar con un nombre las que
usas a menudo (favoritos). Este capítulo explica cómo funciona cada uno, qué ves en pantalla y qué
reglas siguen los nombres de tus favoritos.

Al terminar sabrás:

- qué consultas se guardan en el historial y por cuánto tiempo;
- cómo leer el panel «Historial de queries» y volver a usar una consulta pasada;
- cómo se guardan, nombran, organizan y eliminan las consultas favoritas, y dónde quedan guardadas.

**Requisitos previos:** saber crear una conexión y ejecutar consultas (capítulos anteriores).

> **Estado en esta versión:** el panel «Historial de queries» y la gestión de favoritos ya existen
> dentro de ChuspaDB, pero todavía no están conectados a la ventana principal: no tienen botón ni
> menú, y las consultas del editor aún no se anotan solas en el historial. Este capítulo describe cómo
> funcionan; los pasos de acceso desde la ventana principal se agregarán cuando se integren.

## Explicación detallada paso a paso

### Cómo se registra el historial

- Cada consulta que ejecutas se anota con: la fecha y hora, el texto SQL, la conexión (base de datos)
  donde se ejecutó, cuánto tardó y si terminó bien o con error.
- El historial guarda **las últimas 50 consultas**. Al ejecutar la número 51, la más antigua se
  descarta automáticamente.
- El historial es de la **sesión actual**: al cerrar ChuspaDB se vacía.
- No se registran consultas vacías.

### Cómo leer el panel «Historial de queries»

El panel tiene, arriba, el título **Historial de queries** y el botón **Limpiar**; debajo, la lista de
consultas. Cada fila se ve así:

```
[06/12/26 22:15] SELECT nombre, email FROM clientes WHERE activo = 1
```

- Entre corchetes va la fecha y hora en el formato corto de tu sistema.
- Si la consulta tiene más de 60 caracteres, se corta y termina en `...`.
- Si no hay consultas, la lista muestra **Sin historial**.
- Mientras se carga, la lista muestra **⏳ Cargando historial...** y el botón **Limpiar** queda
  deshabilitado.

### Cómo buscar una consulta pasada

1. Recorre la lista de arriba hacia abajo: las consultas aparecen en el orden en que se ejecutaron,
   de la más antigua a la más reciente.
2. Guíate por la hora entre corchetes y por el comienzo del texto SQL.
3. ChuspaDB también puede separar internamente las consultas por conexión y mostrar solo las que
   terminaron bien; esos filtros todavía no tienen un control visible en el panel.

### Cómo cargar una consulta del historial al editor

1. Haz **doble clic** sobre la fila de la consulta.
2. El texto completo de la consulta (no la versión recortada con `...`) se envía al editor SQL.
3. Revisa la consulta y pulsa **Ejecutar (Ctrl+Enter)**.

Un clic simple solo selecciona la fila; hace falta el doble clic. Mientras el historial se está
cargando, el doble clic no hace nada.

### Cómo limpiar el historial

Pulsa **Limpiar**. La lista queda vacía y muestra **Sin historial**.

### Cómo guardar, nombrar y eliminar favoritos

Cada favorito tiene:

| Dato | Obligatorio | Ejemplo |
|---|---|---|
| Nombre | Sí | `Clientes activos` |
| Consulta SQL | Sí | `SELECT * FROM clientes WHERE activo = 1;` |
| Motor | Sí | `SQLITE`, `MYSQL` o `POSTGRESQL` |
| Categoría | No | `Reportes` |
| Fecha de creación | Automática | `2026-12-06T22:15:30.123456` |

Reglas:

1. **Guardar:** el favorito se guarda al instante en tu equipo, en
   `~/.chuspadb/favoritos.json` (`~` es tu carpeta personal). Sigue disponible al volver a abrir
   ChuspaDB.
2. **Nombrar:** el nombre no puede repetirse. ChuspaDB ignora mayúsculas y espacios al inicio o al
   final, así que `Clientes activos`, `clientes ACTIVOS` y `  Clientes activos ` cuentan como el mismo
   nombre. Si lo repites, verás: «Ya existe una consulta guardada con el nombre: Clientes activos».
3. **Organizar:** la categoría es opcional y sirve para agrupar favoritos (por ejemplo `Reportes` o
   `Mantenimiento`). Al buscar por categoría tampoco importan las mayúsculas.
4. **Eliminar:** se elimina por nombre, con las mismas reglas de mayúsculas y espacios. Si el nombre
   no existe, no pasa nada.

Si al guardar o eliminar falla la escritura del archivo, ChuspaDB deshace el cambio: el favorito no
queda a medias.

## Ejemplos completos de principio a fin

### Ejemplo 1: volver a ejecutar una consulta de hace un rato

Datos de entrada: una conexión SQLite `tienda` abierta, donde ejecutaste en este orden:

1. `SELECT * FROM productos;`
2. `SELECT nombre, email FROM clientes WHERE activo = 1;`
3. `UPDATE productos SET precio = precio * 1.1 WHERE categoria = 'bebidas';`

Pasos:

1. Abre el panel **Historial de queries**.
2. Verás tres filas, en el mismo orden en que las ejecutaste, cada una con su hora entre corchetes. La
   tercera se muestra recortada: `UPDATE productos SET precio = precio * 1.1 WHERE categoria =...`
   (60 caracteres y `...`).
3. Haz doble clic en la segunda fila.
4. Resultado obtenido: el editor recibe `SELECT nombre, email FROM clientes WHERE activo = 1;`.
5. Pulsa **Ejecutar (Ctrl+Enter)**: la consulta se vuelve a ejecutar y queda anotada como cuarta fila
   del historial.

### Ejemplo 2: guardar dos favoritos y eliminar uno

Datos de entrada:

| Nombre | Consulta | Motor | Categoría |
|---|---|---|---|
| `Clientes activos` | `SELECT * FROM clientes WHERE activo = 1;` | `SQLITE` | `Reportes` |
| `Ventas del mes` | `SELECT SUM(total) FROM ventas WHERE fecha >= '2026-12-01';` | `SQLITE` | `Reportes` |

Pasos:

1. Guarda el favorito `Clientes activos` con la categoría `Reportes`.
2. Guarda `Ventas del mes` con la misma categoría.
3. Intenta guardar otro favorito llamado `clientes activos`.
   Resultado obtenido: «Ya existe una consulta guardada con el nombre: clientes activos». No se guarda.
4. Elimina el favorito `VENTAS DEL MES`.
   Resultado obtenido: se elimina `Ventas del mes`, porque no importan las mayúsculas.
5. Cierra y vuelve a abrir ChuspaDB.
   Resultado obtenido: el archivo `~/.chuspadb/favoritos.json` contiene solo:

```json
[ {
  "nombre" : "Clientes activos",
  "sql" : "SELECT * FROM clientes WHERE activo = 1;",
  "motor" : "SQLITE",
  "fechaCreacion" : "2026-12-06T22:15:30.123456",
  "categoria" : "Reportes"
} ]
```

(La fecha será la del momento en que lo guardaste.)

## Errores frecuentes y consejos prácticos

| Problema | Causa | Cómo resolverlo |
|---|---|---|
| «Ya existe una consulta guardada con el nombre: …» | Ese nombre ya está usado, aunque cambien las mayúsculas | Elige otro nombre o elimina antes el favorito anterior |
| La consulta que buscas no está en el historial | Se cerró ChuspaDB o ya hubo más de 50 consultas después | Guarda como favoritas las consultas que quieras conservar |
| La fila del historial termina en `...` | La consulta tiene más de 60 caracteres | Haz doble clic: al editor llega la consulta completa |
| El doble clic no hace nada | El historial se está cargando («⏳ Cargando historial...») | Espera a que termine la carga y vuelve a intentar |
| La lista muestra un mensaje que empieza con «❌» | No se pudo leer el historial (por ejemplo, se perdió la conexión) | Lee el motivo después de «❌», revisa la conexión y vuelve a abrir el panel |
| Los favoritos no cargan tras editar `favoritos.json` a mano | El archivo quedó con un formato inválido o con nombres repetidos | Restaura una copia del archivo o corrige el JSON |

Consejos:

- Usa nombres descriptivos y una categoría para encontrar rápido tus favoritos.
- Para llevar tus favoritos a otro equipo, copia `~/.chuspadb/favoritos.json`.
- **Limpiar** solo borra el historial de la sesión; no afecta a tus favoritos.

## Navegación del manual

- [Índice del manual](../README.md)
- [Capítulo anterior: Visor de resultados y estadísticas](../08-visor-de-resultados-y-estadisticas/README.md)
- [Capítulo siguiente: Generadores SQL y CREATE TABLE](../10-generadores-sql-y-create-table/README.md)
