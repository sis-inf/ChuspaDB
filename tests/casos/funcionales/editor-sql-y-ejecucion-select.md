
# Plan de pruebas manuales: editor SQL y ejecución de consultas SELECT

## 1. Objetivo y alcance

### Objetivo

Verificar manualmente el funcionamiento del editor SQL de ChuspaDB, comprobando el resaltado de sintaxis, la escritura de sentencias SQL, la ejecución de consultas SELECT y la visualización de los resultados obtenidos.

Las pruebas se basan en el comportamiento implementado en:

- `src/main/java/edu/sisinf/estante/controller/PanelEditorSQLController.java`
- `src/main/java/edu/sisinf/estante/servicio/EjecutorQuery.java`

### Alcance

Se cubrirán las siguientes funcionalidades:

- Escritura y edición de sentencias SQL.
- Resaltado de palabras clave, cadenas de texto y comentarios.
- Ejecución mediante el botón Ejecutar.
- Ejecución mediante el atajo Ctrl + Enter.
- Consultas SELECT simples.
- Consultas SELECT con WHERE.
- Consultas con JOIN.
- Consultas con GROUP BY.
- Consultas con ORDER BY.
- Consultas que devuelven cero filas.
- Selección parcial del texto en el editor.
- Comportamiento del editor vacío.
- Comentarios SQL.
- Errores de sintaxis y visualización de mensajes.
- Limpieza del contenido del editor.

### Pantallas cubiertas

- Ventana principal de ChuspaDB.
- Panel del editor SQL: `src/main/resources/fxml/PanelEditorSQL.fxml`.
- Panel de resultados: `src/main/resources/fxml/PanelResultadoQuery.fxml`.

El flujo cubierto comprende la escritura de una consulta en el editor, su envío mediante el controlador, la ejecución a través de EjecutorQuery y la presentación del resultado.

### Fuera del alcance

- Ejecución de operaciones INSERT, UPDATE y DELETE.
- Creación y eliminación de tablas.
- Administración de usuarios y permisos.
- Exportación de resultados.
- Historial y consultas favoritas.
- Pruebas específicas de servidores MySQL y PostgreSQL.
- Cancelación de consultas y pruebas de concurrencia.

---

## 2. Entorno y precondiciones

### Entorno de pruebas

- Sistema operativo: Windows 10/11, Linux o macOS.
- JDK: versión 17 o superior.
- Maven: versión 3.8 o superior.
- Rama del repositorio: `dev`.
- Motor de base de datos: SQLite.
- Base de datos: archivo SQLite local.
- Aplicación: ChuspaDB.

### Precondiciones

1. Disponer de JDK 17 o superior instalado.
2. Disponer de Maven 3.8 o superior.
3. Obtener el repositorio ChuspaDB y utilizar la rama `dev`.
4. Registrar el SHA del commit utilizado para las pruebas.
5. Preparar un archivo local de base de datos SQLite.
6. Cargar los datos de prueba del archivo `examples/datos-prueba.sql`.
7. Verificar que existan las tablas `productos` y `clientes`.
8. Iniciar la aplicación desde la raíz del proyecto mediante:

```bash
mvn javafx:run
```

9. Abrir ChuspaDB y establecer una conexión con el archivo SQLite preparado.
10. Verificar que la conexión aparezca activa antes de ejecutar las consultas.

**Importante:** el archivo `examples/datos-prueba.sql` elimina y vuelve a crear las tablas de prueba. Utilizar una base de datos desechable, sin información importante.

SQLite no requiere un servidor externo. MySQL y PostgreSQL quedan fuera de esta suite.

### Datos de prueba

La tabla `productos` debe contener:

| id | nombre | precio | stock |
|---|---|---:|---:|
| 1 | Teclado Mecanico | 45.50 | 12 |
| 2 | Mouse Inalambrico | 18.99 | 25 |
| 3 | Monitor 24 Pulgadas | 149.90 | 7 |
| 4 | Memoria USB 64GB | 9.75 | 40 |
| 5 | Laptop Ultraligera | 899.99 | 3 |

La tabla `clientes` debe contener:

| id | nombre |
|---|---|
| 1 | Carlos Mendoza |
| 2 | Lucia Herrera |
| 3 | Miguel Rojas |
| 4 | Andrea Flores |
| 5 | Sofia Vargas |

### Insumos SQL embebidos listos para copiar

**SQL-01. SELECT simple**

```sql
SELECT id, nombre, precio
FROM productos
ORDER BY id;
```

**SQL-02. SELECT con WHERE**

```sql
SELECT id, nombre, precio
FROM productos
WHERE id = 2;
```

**SQL-03. SELECT con JOIN**

```sql
SELECT p.id, p.nombre AS producto, c.nombre AS cliente
FROM productos p
INNER JOIN clientes c ON c.id = p.id
ORDER BY p.id;
```

**SQL-04. SELECT con GROUP BY**

```sql
SELECT
    CASE
        WHEN stock >= 10 THEN 'Stock alto'
        ELSE 'Stock bajo'
    END AS categoria,
    COUNT(*) AS cantidad
FROM productos
GROUP BY
    CASE
        WHEN stock >= 10 THEN 'Stock alto'
        ELSE 'Stock bajo'
    END
ORDER BY categoria;
```

**SQL-05. SELECT con ORDER BY**

```sql
SELECT id, nombre, precio
FROM productos
ORDER BY precio DESC;
```

**SQL-06. Consulta sin resultados**

```sql
SELECT id, nombre
FROM productos
WHERE precio > 1000;
```

**SQL-07. Consulta de límite o borde**

```sql
SELECT id, nombre, precio
FROM productos
WHERE precio = 9.75;
```

**SQL-08. Consulta con comentario SQL**

```sql
-- Consulta de prueba con comentario
SELECT id, nombre
FROM productos
WHERE id = 1;
```

**SQL-09. Consulta con error de sintaxis**

```sql
SELECT FROM productos;
```

**SQL-10. Consulta para selección parcial**

```sql
SELECT id, nombre
FROM productos
WHERE id = 2;
```

---

## 3. Casos de prueba

### DB-SQL-01. Resaltado de palabras clave SQL

**Tipo:** Válido.

**Escenario:** Comprobar el resaltado de sintaxis del editor.

**Datos de entrada:**

```sql
-- Consulta de resaltado
SELECT
    CASE
        WHEN stock >= 10 THEN 'Stock alto'
        ELSE 'Stock bajo'
    END AS categoria
FROM productos
GROUP BY categoria
ORDER BY categoria;
```

**Pasos de ejecución:**

1. Abrir el panel del editor SQL.
2. Copiar la sentencia proporcionada.
3. Pegarla en el editor.
4. Observar las palabras clave, cadenas y comentarios.

**Resultado esperado:**

- Las palabras clave SQL deben resaltarse.
- Las cadenas de texto deben diferenciarse visualmente.
- Los comentarios deben mostrarse con su estilo correspondiente.
- El editor debe conservar el texto escrito.

### DB-SQL-02. Ejecución de SELECT simple

**Tipo:** Válido.

**Escenario:** Consultar todos los productos registrados.

**Datos de entrada:** SQL-01.

**Pasos de ejecución:**

1. Abrir una conexión SQLite.
2. Copiar SQL-01 en el editor.
3. Presionar el botón Ejecutar.
4. Observar el panel de resultados.

**Resultado esperado:**

- La consulta debe ejecutarse correctamente.
- Deben aparecer las columnas id, nombre y precio.
- Deben mostrarse cinco registros.
- Los datos deben coincidir con la tabla productos.

### DB-SQL-03. Ejecución de SELECT con WHERE

**Tipo:** Válido.

**Escenario:** Consultar un producto mediante su identificador.

**Datos de entrada:** SQL-02.

**Pasos de ejecución:**

1. Pegar la consulta SQL-02.
2. Presionar Ejecutar.
3. Revisar el resultado obtenido.

**Resultado esperado:**

Debe aparecer un único registro:

- id: 2.
- nombre: Mouse Inalambrico.
- precio: 18.99.

### DB-SQL-04. Ejecución de consulta JOIN

**Tipo:** Válido.

**Escenario:** Relacionar productos y clientes mediante INNER JOIN.

**Datos de entrada:** SQL-03.

**Pasos de ejecución:**

1. Copiar SQL-03.
2. Pegarla en el editor.
3. Presionar Ejecutar.
4. Revisar las columnas y registros.

**Resultado esperado:**

- La consulta debe ejecutarse correctamente.
- Deben aparecer las columnas id, producto y cliente.
- Deben mostrarse cinco registros relacionados.
- Los nombres deben corresponder a los datos de prueba.

### DB-SQL-05. Ejecución de GROUP BY

**Tipo:** Válido.

**Escenario:** Agrupar productos según su cantidad de stock.

**Datos de entrada:** SQL-04.

**Pasos de ejecución:**

1. Pegar SQL-04 en el editor.
2. Presionar Ejecutar.
3. Revisar los grupos obtenidos.

**Resultado esperado:**

Deben aparecer dos grupos:

- Stock alto: 3 productos.
- Stock bajo: 2 productos.

La columna cantidad debe mostrar los valores correctos.

### DB-SQL-06. Ejecución de ORDER BY

**Tipo:** Válido.

**Escenario:** Ordenar productos por precio descendente.

**Datos de entrada:** SQL-05.

**Pasos de ejecución:**

1. Pegar SQL-05.
2. Presionar Ejecutar.
3. Revisar el orden de los productos.

**Resultado esperado:**

Los productos deben aparecer en el siguiente orden:

1. Laptop Ultraligera.
2. Monitor 24 Pulgadas.
3. Teclado Mecanico.
4. Mouse Inalambrico.
5. Memoria USB 64GB.

### DB-SQL-07. Consulta que devuelve cero filas

**Tipo:** Borde.

**Escenario:** Consultar productos con precio superior a 1000.

**Datos de entrada:** SQL-06.

**Pasos de ejecución:**

1. Pegar SQL-06.
2. Presionar Ejecutar.
3. Revisar el panel de resultados.

**Resultado esperado:**

- La consulta debe ejecutarse sin error.
- Deben conservarse las columnas id y nombre.
- Debe indicarse que existen cero filas.
- No deben aparecer registros.

### DB-SQL-08. Consulta con valor límite

**Tipo:** Borde.

**Escenario:** Buscar un producto con precio exactamente igual a 9.75.

**Datos de entrada:** SQL-07.

**Pasos de ejecución:**

1. Pegar SQL-07.
2. Presionar Ejecutar.
3. Revisar el registro obtenido.

**Resultado esperado:**

Debe aparecer un único registro:

- id: 4.
- nombre: Memoria USB 64GB.
- precio: 9.75.

### DB-SQL-09. Ejecución con comentarios SQL

**Tipo:** Válido.

**Escenario:** Verificar el procesamiento de comentarios de una línea.

**Datos de entrada:** SQL-08.

**Pasos de ejecución:**

1. Copiar SQL-08.
2. Pegarla en el editor.
3. Presionar Ejecutar.
4. Revisar el resultado.

**Resultado esperado:**

- El comentario debe reconocerse visualmente.
- La consulta SELECT debe ejecutarse correctamente.
- Debe aparecer el producto con id 1.
- El comentario no debe impedir la ejecución.

### DB-SQL-10. Ejecución con selección parcial

**Tipo:** Borde.

**Escenario:** Verificar el comportamiento cuando se selecciona solamente una parte de la sentencia SQL.

**Datos de entrada:** SQL-10.

**Pasos de ejecución:**

1. Pegar SQL-10 completo en el editor.
2. Seleccionar únicamente el texto `WHERE id = 2;`.
3. Presionar Ctrl + Enter.
4. Revisar los resultados obtenidos.

**Resultado esperado:**

- El controlador debe enviar el contenido completo del editor.
- La consulta ejecutada debe corresponder al SELECT completo.
- Debe aparecer el producto Mouse Inalambrico con id 2.
- No debe interpretarse la selección parcial como una consulta independiente.

### DB-SQL-11. Ejecución con editor vacío

**Tipo:** Borde.

**Escenario:** Comprobar el comportamiento del editor cuando no contiene ninguna sentencia.

**Datos de entrada:**

```text

```

**Pasos de ejecución:**

1. Abrir el editor SQL.
2. Dejar el contenido completamente vacío.
3. Presionar Ejecutar.
4. Repetir la prueba utilizando Ctrl + Enter.

**Resultado esperado:**

- No debe enviarse ninguna consulta.
- No debe iniciarse la ejecución SQL.
- El indicador de progreso debe permanecer oculto.
- No debe producirse una excepción por sentencia vacía.

### DB-SQL-12. Error de sintaxis SQL

**Tipo:** Inválido.

**Escenario:** Comprobar el manejo de errores cuando la consulta presenta una sintaxis incorrecta.

**Datos de entrada:** SQL-09.

**Pasos de ejecución:**

1. Copiar SQL-09.
2. Pegarla en el editor.
3. Presionar Ejecutar.
4. Observar el panel de resultados.

**Resultado esperado:**

- La consulta debe ser rechazada por el motor SQLite.
- Debe mostrarse un mensaje de error comprensible.
- El mensaje debe permitir identificar el problema de sintaxis.
- No deben mostrarse resultados como si la consulta fuera correcta.

El texto exacto del error puede variar según la versión del controlador SQLite.

### DB-SQL-13. Ejecución mediante Ctrl + Enter

**Tipo:** Válido.

**Escenario:** Verificar el atajo de teclado para ejecutar consultas.

**Datos de entrada:** SQL-01.

**Pasos de ejecución:**

1. Pegar SQL-01 en el editor.
2. Mantener el cursor dentro del área de edición.
3. Presionar Ctrl + Enter.
4. Revisar el panel de resultados.

**Resultado esperado:**

- Debe iniciarse la ejecución de la consulta.
- Deben mostrarse los cinco productos.
- El indicador de progreso debe activarse durante la ejecución.
- Al finalizar, debe ocultarse el indicador y habilitarse nuevamente el botón Ejecutar.

### DB-SQL-14. Limpieza del editor SQL

**Tipo:** Válido.

**Escenario:** Comprobar el funcionamiento del botón Limpiar.

**Datos de entrada:**

```sql
SELECT id, nombre FROM productos;
```

**Pasos de ejecución:**

1. Pegar la sentencia SQL en el editor.
2. Presionar el botón Limpiar.
3. Observar el contenido del editor.

**Resultado esperado:**

- El contenido SQL debe eliminarse completamente.
- El editor debe quedar vacío.
- No debe ejecutarse ninguna consulta al presionar Limpiar.

---

## 4. Plantilla de registro de resultados

La siguiente tabla debe utilizarse durante la ejecución manual de los casos de prueba.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-SQL-01 | | | | |
| DB-SQL-02 | | | | |
| DB-SQL-03 | | | | |
| DB-SQL-04 | | | | |
| DB-SQL-05 | | | | |
| DB-SQL-06 | | | | |
| DB-SQL-07 | | | | |
| DB-SQL-08 | | | | |
| DB-SQL-09 | | | | |
| DB-SQL-10 | | | | |
| DB-SQL-11 | | | | |
| DB-SQL-12 | | | | |
| DB-SQL-13 | | | | |
| DB-SQL-14 | | | | |

### Consideraciones para el registro

- **Pasa:** el comportamiento real coincide con el resultado esperado.
- **Falla:** el comportamiento real no cumple el resultado esperado.
- **Bloqueado:** no fue posible ejecutar el caso por una dependencia o condición externa.

Cada resultado debe contar con evidencia verificable, preferentemente capturas de pantalla.

Cuando se confirme un error, se debe crear un issue de tipo bug y registrar su número en la columna correspondiente.

La información recopilada servirá para elaborar el informe de ejecución de pruebas manuales.
