# Capítulo 5. # Explorador de esquemas y tablas

## 1. Propósito y qué aprenderás en este capítulo

El explorador de esquemas y tablas permite consultar la organización de una base de datos y conocer la estructura de sus tablas.

En este capítulo aprenderás a:

- Identificar las conexiones guardadas en el árbol lateral.
- Reconocer los esquemas o bases de datos disponibles.
- Consultar las tablas existentes mediante consultas SQL.
- Examinar los nombres de las columnas, sus tipos de datos y restricciones.
- Identificar claves primarias (PK), claves foráneas (FK) y campos que admiten valores nulos.

### Requisitos previos

Antes de comenzar necesitas:

- Tener ChuspaDB instalado y en funcionamiento.
- Disponer de una conexión SQLite, MySQL o PostgreSQL configurada.
- Contar con permisos para consultar los metadatos de la base de datos.
- Conocer las operaciones básicas del editor SQL.

Para los ejemplos de este capítulo se utilizará una base de datos académica de demostración creada a partir de `data/raw/seed_sqlite_academico.sql`.

## 2. Explicación detallada paso a paso

### 2.1. Identificar las conexiones

Al iniciar ChuspaDB, el panel izquierdo muestra el árbol de conexiones guardadas.

Cada conexión representa un acceso configurado a una base de datos.

Para abrir una conexión:

1. Localiza la conexión en el panel izquierdo.
2. Haz doble clic sobre ella.
3. Espera a que se establezca la conexión.
4. Comprueba que aparece el esquema correspondiente debajo de la conexión.

En SQLite, el esquema principal suele identificarse como `main`.

### 2.2. Reconocer los esquemas

Un esquema permite organizar los objetos de una base de datos.

En SQLite, el esquema `main` corresponde a la base de datos principal abierta.

En otros motores, como MySQL y PostgreSQL, la organización y denominación de los esquemas depende del motor y de la conexión utilizada.

**Importante:** en la versión de `dev` examinada, la aplicación permite visualizar el esquema `main`, pero la carga de sus tablas en el árbol todavía no está conectada desde `App.java`. Por tanto, no debe interpretarse la ausencia de tablas como una base de datos vacía.

### 2.3. Consultar las tablas existentes

Mientras la carga visual de tablas no esté integrada, puedes consultar los objetos existentes mediante el editor SQL.

Para SQLite, ejecuta:

```sql
SELECT name
FROM sqlite_master
WHERE type = 'table'
ORDER BY name;
```

La consulta devuelve los nombres de las tablas de la base de datos principal.

### 2.4. Consultar la estructura de una tabla

SQLite permite consultar los metadatos de una tabla mediante `PRAGMA table_info`.

Por ejemplo:

```sql
PRAGMA table_info(estudiantes);
```

El resultado permite identificar:

- `cid`: posición de la columna.
- `name`: nombre de la columna.
- `type`: tipo de dato.
- `notnull`: indica si se exige un valor.
- `dflt_value`: valor predeterminado.
- `pk`: indica si la columna forma parte de la clave primaria.

Para consultar las claves foráneas:

```sql
PRAGMA foreign_key_list(estudiantes);
```

Esta consulta permite identificar las columnas que referencian otras tablas.

**Nota sobre el panel de información:** aunque el proyecto contiene `PanelInfoTablaController` y `PanelInfoTabla.fxml`, su integración en la ventana principal no está completada en la versión examinada. El panel visual tampoco presenta actualmente una columna específica para mostrar las claves foráneas. Por ello, los comandos anteriores constituyen una alternativa verificable para consultar los metadatos.

### 2.5. Actualizar el árbol después de modificar tablas

Cuando se crea o elimina una tabla, es necesario volver a consultar los objetos de la base de datos para comprobar los cambios.

En ChuspaDB existe un botón de refresco en el panel de conexiones. Su funcionamiento actual permite actualizar la lista de conexiones guardadas.

Sin embargo, todavía no existe un flujo integrado que vuelva a cargar automáticamente las tablas de un esquema después de ejecutar una sentencia `CREATE TABLE` o `DROP TABLE`.

Como alternativa, vuelve a ejecutar:

```sql
SELECT name
FROM sqlite_master
WHERE type = 'table'
ORDER BY name;
```

Así podrás comprobar qué tablas existen realmente en la base de datos.

## 3. Ejemplos completos de principio a fin

### Ejemplo 1. Consultar las tablas de una base de datos académica

**Objetivo:** identificar las tablas disponibles en una base de datos SQLite.

**Datos de entrada:**

Base de datos: `academico.db`

Archivo de preparación: `data/raw/seed_sqlite_academico.sql`

**Pasos:**

1. Abre ChuspaDB.
2. Crea una conexión SQLite.
3. Selecciona el archivo `academico.db` en el campo Base de datos.
4. Utiliza el botón **Probar conexión**.
5. Guarda la conexión.
6. Abre la conexión mediante doble clic.
7. Selecciona el editor SQL.
8. Ejecuta:

```sql
SELECT name
FROM sqlite_master
WHERE type = 'table'
ORDER BY name;
```

**Resultado esperado:**

| name |
|---|
| carreras |
| docentes |
| estudiantes |
| inscripciones |
| materias |

La base académica contiene cinco tablas.

### Ejemplo 2. Examinar las columnas y claves de estudiantes

**Objetivo:** identificar la estructura de la tabla `estudiantes` y sus relaciones.

**Datos de entrada:**

Tabla: `estudiantes`

Base de datos: `academico.db`

**Pasos:**

1. Abre la conexión SQLite utilizada en el ejemplo anterior.
2. Accede al editor SQL.
3. Ejecuta:

```sql
PRAGMA table_info(estudiantes);
```

4. Examina los nombres y tipos de datos devueltos.
5. Identifica la columna cuya propiedad `pk` tiene valor `1`.
6. Ejecuta:

```sql
PRAGMA foreign_key_list(estudiantes);
```

**Resultado esperado:**

La tabla `estudiantes` contiene nueve columnas:

| Columna | Tipo | Restricción |
|---|---|---|
| id | INTEGER | Clave primaria |
| matricula | TEXT | NOT NULL |
| nombres | TEXT | NOT NULL |
| apellidos | TEXT | NOT NULL |
| email | TEXT | NOT NULL |
| telefono | TEXT | Admite NULL |
| fecha_nacimiento | TEXT | NOT NULL |
| fecha_ingreso | TEXT | NOT NULL |
| carrera_id | INTEGER | NOT NULL, clave foránea |

La clave primaria corresponde a `id`.

La clave foránea `carrera_id` referencia la columna `id` de la tabla `carreras`.

De esta manera puedes reconocer la estructura de una tabla y sus relaciones sin depender del panel visual de metadatos.

## 4. Errores frecuentes y consejos prácticos

| Problema | Posible causa | Solución |
|---|---|---|
| No aparece ninguna tabla en el árbol. | La carga de tablas no está integrada en la versión examinada. | Comprueba los objetos mediante una consulta a `sqlite_master`. |
| No se puede abrir la conexión. | La ruta del archivo es incorrecta o no existen permisos de acceso. | Comprueba la ruta y utiliza Probar conexión. |
| Una consulta no encuentra la tabla. | El nombre de la tabla es incorrecto o pertenece a otra base de datos. | Ejecuta una consulta a `sqlite_master` para comprobar los nombres disponibles. |
| No se muestran las claves foráneas en el panel de información. | La vista actual no incluye esa información. | Utiliza `PRAGMA foreign_key_list(nombre_tabla)` en SQLite. |
| El árbol no refleja una tabla recién creada. | No existe una actualización integrada de los nodos de tablas. | Vuelve a consultar `sqlite_master` para verificar los cambios. |

### Consejos prácticos

- Conserva una copia de seguridad antes de realizar modificaciones en una base de datos.
- Utiliza nombres claros para las tablas y columnas.
- Comprueba las relaciones entre tablas antes de eliminar objetos.
- Diferencia las claves primarias de las claves foráneas.
- No confundas la ausencia de elementos en el árbol con la ausencia de tablas en la base de datos.

## 5. Navegación del manual

- [Volver al índice del Manual de Usuario](../README.md).
- [Capítulo anterior: Gestión de conexiones MySQL y PostgreSQL](../04-gestion-de-conexiones-mysql-postgresql/README.md).
- [Capítulo siguiente: Editor SQL y consultas SELECT](../06-editor-sql-y-consultas-select/README.md).
