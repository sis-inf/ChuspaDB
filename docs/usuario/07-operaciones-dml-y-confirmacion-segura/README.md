# Capítulo 07. Operaciones DML y confirmación segura

## 1. Propósito y qué aprenderás en este capítulo

ChuspaDB permite insertar, actualizar y eliminar registros mediante
sentencias SQL. Algunas operaciones presentan advertencias de
confirmación para reducir el riesgo de pérdida accidental de datos.

En este capítulo aprenderás a:

- Insertar registros mediante INSERT.
- Modificar registros mediante UPDATE.
- Eliminar registros mediante DELETE.
- Comprender las advertencias de confirmación.
- Identificar los riesgos de ejecutar operaciones sin WHERE.
- Interpretar la cantidad de filas afectadas.
- Cancelar una operación peligrosa y verificar los datos.

### Requisitos previos

- Tener ChuspaDB en funcionamiento.
- Disponer de una conexión activa a una base de datos.
- Conocer los nombres de las tablas y sus columnas.
- Tener permisos para modificar los datos.
- Utilizar una base de datos de prueba para practicar.

## 2. Explicación detallada paso a paso

### 2.1. Insertar registros con INSERT

INSERT permite agregar nuevos registros a una tabla.

1. Abre una conexión desde el panel izquierdo.
2. Escribe la sentencia INSERT en el editor SQL.
3. Comprueba los nombres de las columnas y sus valores.
4. Pulsa **Ejecutar (Ctrl+Enter)**.
5. Revisa el número de filas afectadas en el panel de resultados.
6. Utiliza SELECT para comprobar los registros insertados.

Ejemplo:

```sql
INSERT INTO productos (id, nombre, stock)
VALUES (1, 'Cuaderno', 10);
```

En la versión examinada, INSERT no se clasifica como una operación
destructiva y no requiere el diálogo de advertencia correspondiente.

### 2.2. Actualizar registros con UPDATE

UPDATE permite modificar los valores de registros existentes.

1. Identifica el registro que deseas modificar.
2. Comprueba su contenido mediante SELECT.
3. Escribe una sentencia UPDATE con una condición WHERE.
4. Pulsa **Ejecutar (Ctrl+Enter)**.
5. Revisa las filas afectadas.
6. Ejecuta SELECT para comprobar los cambios.

Ejemplo:

```sql
UPDATE productos
SET stock = 25
WHERE id = 2;
```

La condición WHERE limita la actualización al producto con
identificador 2.

En la prueba realizada, esta operación actualizó el stock del producto
Lapiz de 20 a 25.

### 2.3. Eliminar registros con DELETE

DELETE permite eliminar registros de una tabla.

1. Comprueba mediante SELECT qué registro deseas eliminar.
2. Escribe la sentencia DELETE con una condición WHERE.
3. Pulsa **Ejecutar (Ctrl+Enter)**.
4. Revisa la advertencia de confirmación.
5. Pulsa **Aceptar** si deseas realizar la eliminación.
6. Comprueba el resultado y las filas afectadas.

Ejemplo:

```sql
DELETE FROM productos
WHERE id = 3;
```

![Diálogo de confirmación de DELETE para eliminar el producto con id 3](./captura-01-confirmacion-dml.png)

La captura muestra el diálogo Confirmar ejecución y la advertencia
de que la consulta DELETE puede ser destructiva.

El cuadro central presenta la sentencia SQL completa, permitiendo
revisar la condición WHERE antes de aceptar la operación.

En el diálogo normal observado aparece el botón Aceptar y el control
de cierre de la ventana. No aparece un botón Cancelar independiente.

### 2.4. Interpretar las filas afectadas

Después de aceptar una operación de escritura, ChuspaDB muestra
la cantidad de filas afectadas y el tiempo de ejecución.

![Resultado de DELETE con una fila afectada y un tiempo de 300 ms](./captura-02-filas-afectadas.png)

La captura muestra la conexión Pruebas DML SQLite activa y la
sentencia DELETE utilizada para eliminar el producto con id 3.

En la parte inferior aparece el resultado exacto de la prueba:
**1 filas afectadas (300 ms)**.

Esto indica que la operación afectó una fila. El tiempo de ejecución
puede variar según el equipo y la base de datos.

Una operación con cero filas afectadas puede indicar que ningún
registro coincide con la condición indicada.

### 2.5. Advertencias para operaciones sin WHERE

Las operaciones UPDATE y DELETE sin una condición WHERE pueden
afectar todos los registros de una tabla.

Por ejemplo:

```sql
DELETE FROM productos;
```

Esta sentencia intenta eliminar todos los registros de productos.

Al ejecutar una operación de este tipo, ChuspaDB presenta una
advertencia especial de peligro.

![Advertencia de DELETE sin WHERE con botones Ejecutar sin WHERE y Cancelar](./captura-04-advertencia-sin-where.png)

La captura muestra el diálogo Confirmar ejecución con una advertencia
que indica que DELETE sin WHERE afectará todas las filas de la tabla.

También aparece un mensaje rojo sobre el riesgo de pérdida masiva
de datos y la sentencia SQL que se pretende ejecutar.

El botón rojo Ejecutar sin WHERE permite continuar con la operación.
El botón Cancelar permite evitar su ejecución.

UPDATE sin WHERE también está contemplado por esta advertencia
según el comportamiento definido en la versión examinada.

Antes de aceptar una operación sin WHERE, verifica que realmente
deseas modificar todos los registros.

### 2.6. Confirmar o cancelar una operación

Al confirmar una operación, ChuspaDB intenta ejecutar la sentencia
SQL sobre la conexión activa.

En el diálogo especial sin WHERE:

- **Ejecutar sin WHERE:** autoriza la ejecución de la sentencia.
- **Cancelar:** evita que se ejecute la sentencia presentada.

Para comprobar que cancelar conserva los datos, ejecuta después
una consulta SELECT.

```sql
SELECT * FROM productos ORDER BY id;
```

![Consulta SELECT que muestra los dos productos conservados tras cancelar DELETE sin WHERE](./captura-03-cancelacion-segura.png)

La captura muestra que, después de cancelar la eliminación masiva,
los productos Cuaderno y Lapiz permanecen en la tabla.

Sus valores de stock son 10 y 25, respectivamente.

El resultado indica 2 filas (1 ms), demostrando que la operación
cancelada no eliminó los registros restantes.

Cancelar una operación pendiente no deshace operaciones que ya
fueron ejecutadas anteriormente.

### 2.7. Precauciones con DROP

DROP permite eliminar objetos de la base de datos, como tablas.

A diferencia de DELETE, que elimina registros, DROP TABLE elimina
la tabla y sus datos.

El comportamiento definido en la versión examinada clasifica DROP
como una operación destructiva que requiere confirmación.

No utilices DROP sobre tablas importantes sin comprobar previamente
la conexión activa y disponer de una copia de seguridad.

### 2.8. Resumen de las advertencias

Según la clasificación de operaciones de la versión examinada:

| Operación | Advertencia prevista |
| --- | --- |
| SELECT | Sin advertencia destructiva |
| INSERT | Sin advertencia destructiva |
| UPDATE con WHERE | Sin advertencia destructiva |
| UPDATE sin WHERE | Advertencia especial |
| DELETE con WHERE | Advertencia destructiva |
| DELETE sin WHERE | Advertencia especial |
| DROP | Advertencia destructiva |

Las advertencias ayudan a prevenir errores, pero no sustituyen
la revisión de la sentencia SQL ni las copias de seguridad.

## 3. Ejemplos completos de principio a fin

### Ejemplo 1. Registrar y actualizar productos

**Objetivo:** insertar tres productos y actualizar el stock de uno.

**Datos de entrada:**

- Motor: SQLite.
- Conexión: Pruebas DML SQLite.
- Archivo: `dml_pruebas.db`.
- Tabla: `productos`.

Los ejemplos utilizan una base de datos de prueba independiente.

**Paso 1.** Abre la conexión Pruebas DML SQLite.

**Paso 2.** Crea la tabla ejecutando la siguiente sentencia:

```sql
CREATE TABLE productos (
    id INTEGER PRIMARY KEY,
    nombre TEXT NOT NULL,
    stock INTEGER NOT NULL
);
```

**Paso 3.** Inserta los tres productos:

```sql
INSERT INTO productos (id, nombre, stock)
VALUES (1, 'Cuaderno', 10),
       (2, 'Lapiz', 20),
       (3, 'Borrador', 15);
```

**Paso 4.** Comprueba los registros insertados:

```sql
SELECT * FROM productos ORDER BY id;
```

**Resultado obtenido:**

| id | nombre | stock |
| ---: | --- | ---: |
| 1 | Cuaderno | 10 |
| 2 | Lapiz | 20 |
| 3 | Borrador | 15 |

**Paso 5.** Actualiza el stock del producto Lapiz:

```sql
UPDATE productos
SET stock = 25
WHERE id = 2;
```

**Resultado obtenido:** el stock del producto Lapiz cambia de 20
a 25, como se comprueba en la consulta final del segundo ejemplo.

Ejecuta cada sentencia por separado mediante el botón Ejecutar.

### Ejemplo 2. Eliminar un producto y cancelar una eliminación masiva

**Objetivo:** eliminar un registro específico y comprobar que cancelar
una operación peligrosa conserva los demás registros.

**Datos de entrada:** los tres productos registrados en el ejemplo
anterior, con el stock de Lapiz actualizado a 25.

**Paso 1.** Escribe la siguiente sentencia:

```sql
DELETE FROM productos
WHERE id = 3;
```

**Paso 2.** Pulsa Ejecutar y revisa el diálogo de confirmación.

**Paso 3.** Pulsa Aceptar.

**Resultado obtenido:** 1 filas afectadas (300 ms).

El producto Borrador fue eliminado.

**Paso 4.** Escribe la siguiente sentencia:

```sql
DELETE FROM productos;
```

**Paso 5.** Pulsa Ejecutar y revisa la advertencia de peligro.

**Paso 6.** Pulsa Cancelar. No pulses Ejecutar sin WHERE.

**Paso 7.** Comprueba los registros restantes:

```sql
SELECT * FROM productos ORDER BY id;
```

**Resultado obtenido:**

| id | nombre | stock |
| ---: | --- | ---: |
| 1 | Cuaderno | 10 |
| 2 | Lapiz | 25 |

El panel de resultados muestra 2 filas (1 ms).

Los dos productos permanecen almacenados, demostrando que cancelar
la eliminación masiva evitó la pérdida de los datos restantes.

## 4. Errores frecuentes y consejos prácticos

- **No existe una conexión activa.**
  Abre una conexión desde el árbol lateral antes de ejecutar SQL.

- **La consulta contiene comillas o paréntesis sin cerrar.**
  Revisa que los textos y las expresiones estén correctamente
  delimitados antes de ejecutar.

- **La operación afecta cero filas.**
  Comprueba mediante SELECT si existen registros que coincidan
  con la condición WHERE.

- **Aparece una advertencia de peligro sin WHERE.**
  Pulsa Cancelar y agrega una condición que limite los registros
  que deseas modificar o eliminar.

- **Se intenta insertar un identificador repetido.**
  Comprueba los identificadores existentes y utiliza un valor
  que no esté registrado cuando la columna sea una clave primaria.

- **La tabla no existe.**
  Verifica la conexión activa y el nombre de la tabla antes de
  ejecutar la sentencia.

### Consejos prácticos

- Comprueba siempre la conexión activa antes de modificar datos.
- Utiliza SELECT con la misma condición WHERE antes de eliminar
  o actualizar registros.
- Lee completamente la consulta mostrada en el diálogo.
- No confirmes operaciones masivas si desconoces sus consecuencias.
- Comprueba las filas afectadas después de cada operación.
- Realiza copias de seguridad antes de modificar datos importantes.
- Practica las operaciones destructivas en bases de datos de prueba.

### Versión verificada

Las pruebas y capturas corresponden a ChuspaDB, rama dev,
revisión `5abbe34`.

Se revisaron los componentes de confirmación, validación y ejecución
de consultas SQL.

Se comprobaron mediante la aplicación las operaciones INSERT,
UPDATE, DELETE con WHERE y la cancelación de DELETE sin WHERE.

También se verificaron las advertencias de UPDATE sin WHERE y DROP,
y se comprobó que los registros permanecieron intactos al cancelar
estas operaciones.

## 5. Navegación del manual

- [Volver al índice del Manual de Usuario](../README.md).
- [Capítulo anterior: Editor SQL y consultas SELECT](../06-editor-sql-y-consultas-select/README.md).
- [Capítulo siguiente: Visor de resultados y estadísticas](../08-visor-de-resultados-y-estadisticas/README.md).
