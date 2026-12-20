# Capítulo 10: Generadores SQL y CREATE TABLE

## 1. Propósito y qué aprenderás en este capítulo

Los generadores SQL de ChuspaDB permiten preparar sentencias para consultar, insertar, modificar y eliminar registros, además de generar instrucciones para crear tablas.

En este capítulo aprenderás a:

- Generar consultas SELECT.
- Preparar sentencias INSERT, UPDATE y DELETE.
- Generar sentencias CREATE TABLE.
- Identificar diferencias entre SQLite, MySQL y PostgreSQL.
- Revisar las sentencias antes de ejecutarlas.

### Requisitos previos

- Tener ChuspaDB instalado y funcionando.
- Contar con una conexión a una base de datos de prueba.
- Tener instalado JDK 25 con JShell y Maven (la versión de JavaFX utilizada en `dev` requiere JDK 25 como mínimo).
- Disponer de permisos para realizar las operaciones correspondientes.

## 2. Explicación detallada paso a paso

### 2.1. Preparar el entorno

La generación de sentencias se realiza mediante JShell utilizando las herramientas incluidas en el proyecto. El editor SQL de ChuspaDB permite revisar y ejecutar las sentencias obtenidas.

1. Abrir PowerShell en la carpeta del proyecto donde se encuentra el archivo `pom.xml`.
2. Comprobar que `java -version` y `mvn -version` muestran Java 25 y que Maven está disponible. Ejecutar los siguientes comandos:

```powershell
mvn compile dependency:build-classpath "-Dmdep.outputFile=target/cp.txt"
$cp = (Get-Content -Raw target/cp.txt).Trim()
jshell --class-path "target/classes;$cp"
```

3. Importar las herramientas necesarias y configurar una base SQLite de práctica.

```java
import java.util.List;
import edu.sisinf.chuspadb.modelo.*;
import edu.sisinf.chuspadb.dao.*;
import edu.sisinf.chuspadb.servicio.*;

var cfg = new Conexion();
cfg.setNombre("Tienda");
cfg.setTipoMotor(TipoMotor.SQLITE);
cfg.setBasedatos(new java.io.File("tienda.db").getAbsolutePath());

var dao = new ConexionDAOSQLite();
System.out.println(cfg.getBasedatos());
```

4. Crear una tabla de prueba ejecutando la siguiente instrucción una sola vez en JShell.

```java
try (var db = dao.abrir(cfg); var st = db.createStatement()) {
    st.execute("CREATE TABLE IF NOT EXISTS productos (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL)");
}
```

5. Abrir otra terminal en la carpeta del proyecto y ejecutar:

```powershell
mvn javafx:run
```

6. Pulsar el botón **+** del panel izquierdo.
7. En **Nueva conexión**, configurar los siguientes datos:

| Campo | Valor |
| --- | --- |
| Nombre | Tienda |
| Motor | SQLite |
| Base de datos | Ruta completa del archivo tienda.db obtenida anteriormente |

8. Pulsar **Probar conexión**.
9. Si la conexión es correcta, pulsar **Guardar**.
10. Hacer doble clic sobre la conexión Tienda.

### 2.2. Generar una sentencia SELECT

La sentencia SELECT permite consultar los registros almacenados en una tabla.

En JShell ejecutar:

```java
var g = new GeneradorSQL();
var columnas = List.of("id", "nombre");

System.out.println(g.generarSelect("productos", columnas));
```

Resultado generado:

```sql
SELECT id, nombre FROM productos
```

Para ejecutarla:

1. Copiar la sentencia generada.
2. Abrir el editor SQL de ChuspaDB.
3. Verificar que la conexión Tienda esté activa.
4. Pegar la sentencia.
5. Pulsar **Ejecutar (Ctrl+Enter)**.
6. Revisar los registros en el panel de resultados.

### 2.3. Generar una sentencia INSERT

INSERT permite agregar nuevos registros.

Ejecutar en JShell:

```java
System.out.println(g.generarInsert("productos", columnas));
```

Resultado generado:

```sql
INSERT INTO productos (id, nombre) VALUES (?, ?)
```

Los signos de interrogación representan los valores que deben completarse antes de ejecutar manualmente la consulta.

Ejemplo:

```sql
INSERT INTO productos (id, nombre)
VALUES (1, 'Cuaderno');
```

### 2.4. Generar una sentencia UPDATE

UPDATE permite modificar registros existentes.

Ejecutar en JShell:

```java
System.out.println(g.generarUpdate("productos", columnas, "id"));
```

Resultado generado:

```sql
UPDATE productos SET nombre = ? WHERE id = ?
```

Ejemplo con valores:

```sql
UPDATE productos
SET nombre = 'Agenda'
WHERE id = 1;
```

Antes de ejecutar la sentencia, comprobar que el identificador corresponda al registro que se desea modificar.

### 2.5. Generar una sentencia DELETE

DELETE permite eliminar registros de una tabla.

Ejecutar en JShell:

```java
System.out.println(g.generarDelete("productos", "id"));
```

Resultado generado:

```sql
DELETE FROM productos WHERE id = ?
```

Ejemplo con valores:

```sql
DELETE FROM productos WHERE id = 1;
```

Antes de eliminar un registro, verificar los datos mediante una consulta SELECT.

```sql
SELECT id, nombre FROM productos WHERE id = 1;
```

Si la aplicación solicita confirmación, revisar la sentencia antes de aceptar.

### 2.6. Generar sentencias CREATE TABLE

CREATE TABLE permite crear una tabla nueva utilizando la estructura de una tabla existente.

El generador permite adaptar la sentencia al motor de destino.

#### SQLite

Ejecutar en JShell:

```java
var ddl = GeneradorCreateTable.generar("productos", cfg, dao, TipoMotor.SQLITE);
System.out.println(ddl);
```

Resultado:

```sql
CREATE TABLE "productos" (
    "id" INTEGER,
    "nombre" TEXT NOT NULL,
    PRIMARY KEY ("id")
);
```

#### MySQL

Ejecutar en JShell:

```java
System.out.println(GeneradorCreateTable.generar("productos", cfg, dao, TipoMotor.MYSQL));
```

Resultado:

```sql
CREATE TABLE `productos` (
    `id` INTEGER,
    `nombre` TEXT NOT NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

#### PostgreSQL

Ejecutar en JShell:

```java
System.out.println(GeneradorCreateTable.generar("productos", cfg, dao, TipoMotor.POSTGRESQL));
```

Resultado:

```sql
CREATE TABLE "productos" (
    "id" INTEGER,
    "nombre" TEXT NOT NULL,
    PRIMARY KEY ("id")
);
```

### 2.7. Diferencias entre motores

| Característica | SQLite | MySQL | PostgreSQL |
| --- | --- | --- | --- |
| Delimitador generado | Comillas dobles | Acentos graves | Comillas dobles |
| Tipo entero del ejemplo | INTEGER | INTEGER | INTEGER |
| Tipo texto del ejemplo | TEXT | TEXT | TEXT |
| Clave primaria | PRIMARY KEY | PRIMARY KEY | PRIMARY KEY |
| Motor indicado en la sentencia | No especificado | InnoDB | No especificado |

### 2.8. Revisar las sentencias antes de ejecutarlas

Antes de ejecutar una sentencia generada, comprobar los siguientes puntos:

- Verificar la conexión activa.
- Revisar el nombre de la tabla.
- Comprobar los nombres de las columnas.
- Completar los valores representados mediante signos de interrogación.
- Verificar los tipos de datos.
- Revisar las condiciones WHERE.
- Comprobar que la tabla de destino no exista previamente.
- Revisar las restricciones, índices y claves foráneas necesarias.

La sentencia CREATE TABLE genera una estructura vacía. Los registros existentes deben copiarse por separado cuando sea necesario.

## 3. Ejemplos completos de principio a fin

Los siguientes ejemplos utilizan la base SQLite Tienda preparada en la sección 2.1. Las sentencias anteriores de INSERT, UPDATE y DELETE son ilustrativas. Ejecutarlas siguiendo el orden de estos ejemplos.

### Ejemplo 1. Crear una tabla mediante CREATE TABLE

#### Objetivo

Crear una tabla llamada `productos_copia` utilizando la estructura de la tabla `productos`.

#### Datos de entrada

| Parámetro | Valor |
| --- | --- |
| Motor | SQLite |
| Conexión | Tienda |
| Tabla original | productos |
| Tabla de destino | productos_copia |
| Columnas | id, nombre |

#### Procedimiento

1. Generar la sentencia CREATE TABLE para SQLite.
2. Copiar la sentencia generada.
3. Cambiar el nombre de la tabla a `productos_copia`.
4. Pegar la sentencia en el editor SQL de ChuspaDB.

```sql
CREATE TABLE "productos_copia" (
    "id" INTEGER,
    "nombre" TEXT NOT NULL,
    PRIMARY KEY ("id")
);
```

![Sentencia CREATE TABLE cargada en el editor SQL de ChuspaDB](./captura-01-editor.png)

En la captura se observa la conexión Tienda activa, el editor SQL con la sentencia preparada y el panel de estadísticas de la sesión. La sentencia contiene las columnas id y nombre, además de la definición de la clave primaria.

5. Pulsar **Ejecutar (Ctrl+Enter)**.
6. Revisar el resultado de la operación.

![Resultado de la ejecución de CREATE TABLE en ChuspaDB](./captura-02-creacion.png)

El panel inferior muestra 0 filas afectadas (16 ms en esta ejecución). Este resultado es normal porque se creó una tabla vacía. El panel de estadísticas registra una consulta exitosa y ninguna consulta fallida.

7. Pulsar **Limpiar**.
8. Ejecutar la siguiente consulta para verificar la creación de la tabla.

```sql
SELECT name FROM sqlite_master
WHERE type = 'table' AND name = 'productos_copia';
```

#### Resultado obtenido

| name |
| --- |
| productos_copia |

![Verificación de la existencia de productos_copia en SQLite](./captura-03-verificacion.png)

La cuadrícula de resultados muestra una fila con el nombre productos_copia, confirmando que la tabla fue creada correctamente en la base de datos activa. El panel de estadísticas registra dos consultas exitosas y cero fallidas.

### Ejemplo 2. Insertar, consultar, modificar y eliminar un producto

#### Objetivo

Utilizar las plantillas SQL generadas para administrar los registros de la tabla productos.

#### Datos de entrada

| Campo | Valor |
| --- | --- |
| Tabla | productos |
| id | 1 |
| nombre | Cuaderno |
| Nuevo nombre | Agenda |

#### Paso 1. Insertar un producto

Completar la plantilla INSERT y ejecutar la siguiente sentencia:

```sql
INSERT INTO productos (id, nombre)
VALUES (1, 'Cuaderno');
```

Resultado esperado: un registro insertado. Ejecutar INSERT una sola vez; si el identificador 1 ya existe por una práctica anterior, comprobar el registro con SELECT antes de continuar.

#### Paso 2. Consultar el producto

Pulsar **Limpiar** y ejecutar:

```sql
SELECT id, nombre FROM productos
```

Resultado obtenido:

| id | nombre |
| --- | --- |
| 1 | Cuaderno |

![Consulta SELECT mostrando el producto Cuaderno registrado en la tabla productos](./captura-04-consulta.png)

La captura muestra la consulta SELECT en el editor y el resultado en la parte inferior. Se observa una fila con el identificador 1 y el nombre Cuaderno. Las estadísticas muestran tres consultas exitosas y una fallida. La barra inferior conserva el mensaje de clave primaria duplicada de un intento previo de repetir el INSERT; la consulta SELECT devolvió correctamente el registro existente. No se debe repetir el INSERT con el mismo identificador.

#### Paso 3. Modificar el producto

Verificar previamente el registro seleccionado y ejecutar:

```sql
UPDATE productos
SET nombre = 'Agenda'
WHERE id = 1;
```

Comprobar el cambio mediante:

```sql
SELECT id, nombre FROM productos WHERE id = 1;
```

Resultado esperado:

| id | nombre |
| --- | --- |
| 1 | Agenda |

#### Paso 4. Eliminar el producto

Después de comprobar el identificador, ejecutar:

```sql
DELETE FROM productos WHERE id = 1;
```

Aceptar la confirmación si corresponde y consultar nuevamente:

```sql
SELECT id, nombre FROM productos WHERE id = 1;
```

Resultado esperado: cero registros encontrados.

## 4. Errores frecuentes y consejos prácticos

| Problema | Posible causa | Solución |
| --- | --- | --- |
| La tabla no existe. | Nombre incorrecto o conexión equivocada. | Revisar el nombre y la conexión activa. |
| La tabla ya existe. | Se ejecutó CREATE TABLE anteriormente. | Utilizar otro nombre o comprobar la tabla existente. |
| Clave primaria duplicada. | El identificador ya está registrado. | Consultar los registros y utilizar un identificador disponible. |
| Error de sintaxis. | Comillas incorrectas o valores incompletos. | Revisar la sentencia y completar los parámetros. |
| No se modificaron registros. | La condición WHERE no coincide con ninguna fila. | Verificar el identificador mediante SELECT. |
| JShell no reconoce las clases. | El proyecto no fue compilado correctamente. | Ejecutar nuevamente los comandos de preparación del entorno. |
| Error de permisos. | El usuario carece de autorización para realizar la operación. | Verificar los permisos de la conexión. |

### Consejos prácticos

- Practicar inicialmente con una base de datos de prueba.
- Realizar una copia de seguridad antes de modificar información importante.
- Ejecutar una sentencia a la vez.
- Revisar los resultados después de cada operación.
- Utilizar SELECT antes de ejecutar UPDATE o DELETE.
- Comprobar la compatibilidad del SQL con el motor seleccionado.
- Evitar eliminar registros sin una condición WHERE.

## 5. Navegación del manual

- [Capítulo anterior: Historial y favoritos](../09-historial-y-favoritos/README.md)
- [Índice del manual de usuario](../README.md)
- [Capítulo siguiente: Exportación CSV, JSON y Excel](../11-exportacion-csv-json-excel/README.md)
