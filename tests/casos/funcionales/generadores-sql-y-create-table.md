# Planificación manual: generadores SQL y CREATE TABLE

## 1. Objetivo y alcance

Comprobar que las sentencias producidas por GeneradorSQL y
GeneradorCreateTable pueden ejecutarse en SQLite, MySQL y PostgreSQL,
y que las entradas inválidas se rechazan de forma verificable.

Código de referencia:
- src/main/java/edu/sisinf/estante/servicio/GeneradorSQL.java
- src/main/java/edu/sisinf/estante/servicio/GeneradorCreateTable.java

Métodos cubiertos:
- generarSelect(String, List<String>)
- generarInsert(String, List<String>)
- generarUpdate(String, List<String>, String)
- generarDelete(String, String)
- GeneradorCreateTable.generar(String, Conexion, IConexionDAO, TipoMotor)

Pantallas cubiertas:
- Ventana principal de ChuspaDB.
- PanelEditorSQL.fxml: editor y botón «Ejecutar (Ctrl+Enter)».
- PanelResultadoQuery.fxml: visualización del resultado del SELECT.

La generación se invoca directamente mediante JShell para usar los
métodos reales sin suponer la existencia de botones de generación.
La ejecución JDBC permite enlazar los parámetros de las plantillas.

Fuera de alcance:
- Cambios en código Java o configuración del proyecto.
- Rendimiento, carga, seguridad y conexiones a producción.
- Exportación, favoritos e historial.
- Garantizar una copia completa de índices, claves foráneas, triggers
  y restricciones DEFAULT: esta suite verifica columnas, tipos,
  nulabilidad y clave primaria de los ejemplos definidos.

Limitación observada en el código de referencia:
GeneradorSQL concatena los identificadores sin delimitarlos.
Los casos con espacios y palabras reservadas deben comprobar esa
situación y registrar un fallo si el SQL no es ejecutable; no se debe
editar silenciosamente la sentencia generada para marcar el caso Pasa.

## 2. Entorno y precondiciones

### Herramientas y registro

- JDK 17 o superior, con java, javac y jshell disponibles.
- Maven 3.8 o superior.
- Rama dev con esta planificación ya fusionada.
- Registrar sistema operativo, java -version, mvn -version y
  git rev-parse HEAD en el informe.
- Arrancar la aplicación desde dev con mvn javafx:run.
- Si la compilación o el arranque fallan, adjuntar la salida real y
  marcar como Bloqueado los casos afectados; no afirmar que pasaron.

### Aislamiento

Usar exclusivamente bases de datos de pruebas:
- SQLite: archivo local chuspadb-generadores-manual.db situado fuera
  del repositorio. No necesita servidor externo.
- MySQL: base chuspadb_manual en un servidor de pruebas disponible.
- PostgreSQL: base chuspadb_manual en un servidor de pruebas disponible.

MySQL y PostgreSQL solo son necesarios para sus variantes específicas.
Si no están disponibles, registrar esas variantes como Bloqueado.
No modificar datos reales ni publicar contraseñas en las evidencias.

### Acceso a las clases desde JShell

Desde la raíz del repositorio, en Git Bash:

```bash
mvn -DskipTests compile
mvn dependency:build-classpath -Dmdep.outputFile=target/manual-classpath.txt
SEP=":"
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=";" ;;
esac
jshell --class-path "target/classes${SEP}$(cat target/manual-classpath.txt)"
```

Si compile falla, detener la preparación y registrar el bloqueo.
No agregar target ni archivos temporales al control de versiones.

En JShell importar:

```java
import java.sql.*;
import java.util.*;
import edu.sisinf.chuspadb.modelo.*;
import edu.sisinf.chuspadb.dao.*;
import edu.sisinf.chuspadb.servicio.*;
var g = new GeneradorSQL();
```

### Conexión SQLite

```java
var cfg = new Conexion();
cfg.setTipoMotor(TipoMotor.SQLITE);
cfg.setBasedatos(System.getProperty("java.io.tmpdir") + "/chuspadb-generadores-manual.db");
IConexionDAO dao = new ConexionDAOSQLite();
TipoMotor motor = TipoMotor.SQLITE;
Connection db = dao.abrir(cfg);
Statement st = db.createStatement();
```

Para MySQL o PostgreSQL abrir una sesión separada de JShell.
Crear cfg con el constructor vacío y establecer:
- setTipoMotor(TipoMotor.MYSQL) o setTipoMotor(TipoMotor.POSTGRESQL).
- setHost con el host real del servidor de pruebas.
- setPuerto con el puerto real, después de setTipoMotor.
- setBasedatos("chuspadb_manual").
- setUsuario y setPassword con credenciales locales de pruebas.

Usar respectivamente ConexionDAOMySQL o ConexionDAOPostgreSQL,
establecer motor al mismo TipoMotor y abrir db y st como en SQLite.
Las credenciales son una precondición del ejecutor, no datos para
incluir en el documento o en las capturas.

### Preparación común por caso

En cada motor, antes de cada caso que use productos, ejecutar por separado:

```java
st.executeUpdate("DROP TABLE IF EXISTS productos");
st.executeUpdate("DROP TABLE IF EXISTS productos_origen");
st.executeUpdate("CREATE TABLE productos (id INTEGER PRIMARY KEY, nombre VARCHAR(40) NOT NULL)");
st.executeUpdate("INSERT INTO productos (id, nombre) VALUES (1, 'Cuaderno')");
```

Función para observar el contenido:

```java
void verProductos(Connection c) throws SQLException {
    try (var s = c.createStatement();
         var r = s.executeQuery("SELECT id, nombre FROM productos ORDER BY id")) {
        while (r.next()) {
            System.out.println(r.getInt(1) + " | " + r.getString(2));
        }
    }
}
```

Registrar el SQL generado antes de ejecutarlo. En INSERT, UPDATE y DELETE,
usar PreparedStatement; no ejecutar literalmente los signos ? en el editor.

## 3. Casos de prueba

Los casos DB-GEN-01 a DB-GEN-05 se ejecutan en los tres motores.
Registrar cada variante como, por ejemplo, DB-GEN-01 / SQLite.
El ID del caso permanece único y el motor identifica su ejecución.
Reiniciar la preparación común antes de cada variante.

### DB-GEN-01
- Tipo: Válido.
- Escenario: generar y ejecutar SELECT en SQLite, MySQL y PostgreSQL.
- Datos de entrada concretos: tabla productos; columnas [id, nombre];
  fila (1, 'Cuaderno').
- Pasos de ejecución:
  1. Ejecutar la preparación común en el motor correspondiente.
  2. Ejecutar `String sql = g.generarSelect("productos", List.of("id", "nombre"));`.
  3. Imprimir sql y comprobar que es `SELECT id, nombre FROM productos`.
  4. Ejecutar el SQL generado mediante st.executeQuery(sql), recorrer
     el ResultSet e imprimir sus dos columnas.
  5. Conectar ChuspaDB a esa misma base de pruebas, pegar esa sentencia
     sin modificarla en el editor y pulsar «Ejecutar (Ctrl+Enter)».
- Resultado esperado verificable: la ejecución JDBC devuelve una sola
  fila, id 1 y nombre Cuaderno; el editor muestra esos mismos datos.
  Registrar por separado cualquier bloqueo de la interfaz.

### DB-GEN-02
- Tipo: Válido.
- Escenario: generar y ejecutar INSERT en los tres motores.
- Datos de entrada concretos: productos; columnas [id, nombre];
  parámetros 2 y 'Lapiz'.
- Pasos de ejecución:
  1. Ejecutar la preparación común.
  2. Ejecutar `String sql = g.generarInsert("productos", List.of("id", "nombre"));`.
  3. Imprimir sql; debe ser `INSERT INTO productos (id, nombre) VALUES (?, ?)`.
  4. Crear `var ps = db.prepareStatement(sql);`, ejecutar
     `ps.setInt(1, 2); ps.setString(2, "Lapiz");` y
     `System.out.println(ps.executeUpdate());`; cerrar ps.
  5. Ejecutar verProductos(db).
- Resultado esperado verificable: executeUpdate devuelve 1; aparecen
  (1, Cuaderno) y (2, Lapiz), sin cambiar la fila inicial.

### DB-GEN-03
- Tipo: Válido.
- Escenario: generar y ejecutar UPDATE en los tres motores.
- Datos de entrada concretos: productos; columnas [id, nombre]; PK id;
  nuevo nombre 'Cuaderno actualizado'; identificador 1.
- Pasos de ejecución:
  1. Ejecutar la preparación común.
  2. Ejecutar `String sql = g.generarUpdate("productos", List.of("id", "nombre"), "id");`.
  3. Imprimir sql; debe ser `UPDATE productos SET nombre = ? WHERE id = ?`.
  4. Preparar sql; enlazar el parámetro 1 con "Cuaderno actualizado"
     y el parámetro 2 con el entero 1; imprimir executeUpdate y cerrar ps.
  5. Ejecutar verProductos(db).
- Resultado esperado verificable: una fila afectada; id permanece 1;
  nombre es Cuaderno actualizado.

### DB-GEN-04
- Tipo: Válido.
- Escenario: generar y ejecutar DELETE en los tres motores.
- Datos de entrada concretos: productos; PK id; identificador 1.
- Pasos de ejecución:
  1. Ejecutar la preparación común.
  2. Ejecutar `String sql = g.generarDelete("productos", "id");`.
  3. Imprimir sql; debe ser `DELETE FROM productos WHERE id = ?`.
  4. Preparar sql, enlazar el parámetro 1 con el entero 1,
     imprimir executeUpdate y cerrar ps.
  5. Ejecutar `SELECT COUNT(*) FROM productos` y mostrar el valor.
- Resultado esperado verificable: una fila afectada; COUNT(*) es 0.

### DB-GEN-05
- Tipo: Válido.
- Escenario: generar y ejecutar CREATE TABLE en los tres motores.
- Datos de entrada concretos: tabla existente productos de la
  preparación común; cfg, dao y motor correspondientes.
- Pasos de ejecución:
  1. Ejecutar la preparación común y registrar sus columnas y PK.
  2. Ejecutar `String ddl = GeneradorCreateTable.generar("productos", cfg, dao, motor);`.
  3. Imprimir ddl completo, sin editarlo.
  4. Ejecutar `ALTER TABLE productos RENAME TO productos_origen`
     en la base de pruebas, para liberar el nombre original.
  5. Ejecutar `st.executeUpdate(ddl);`.
  6. Insertar (2, 'Lapiz') en la nueva productos y ejecutar verProductos(db).
  7. Intentar insertar otra fila con id 2 y otra con nombre NULL.
- Resultado esperado verificable: el DDL se ejecuta sin error;
  la nueva tabla admite (2, Lapiz), rechaza la PK duplicada y rechaza
  nombre NULL. SQLite/PostgreSQL delimitan nombres con comillas dobles;
  MySQL usa acentos graves y añade ENGINE=InnoDB DEFAULT CHARSET=utf8mb4.
  No exigir que la tabla nueva contenga los datos de productos_origen:
  este generador copia estructura, no filas.

### DB-GEN-06
- Tipo: Borde.
- Escenario: SELECT generado para un nombre de tabla con espacios.
- Datos de entrada concretos: tabla "detalle ventas", columna id,
  fila con id 7. Repetir en los tres motores.
- Pasos de ejecución:
  1. En SQLite/PostgreSQL crear `CREATE TABLE "detalle ventas" (id INTEGER)`;
     en MySQL usar acentos graves para delimitar detalle ventas.
     Eliminar previamente solo esa tabla de pruebas si existe.
  2. Insertar id 7 utilizando el identificador delimitado.
  3. Generar `g.generarSelect("detalle ventas", List.of("id"))` e imprimirlo.
  4. Ejecutar exactamente el SQL generado y registrar resultado o error.
- Resultado esperado verificable: el SQL destinado a esa tabla debería
  ser ejecutable y devolver 7. El código de referencia no delimita
  automáticamente ese nombre; si falla, registrar Falla y abrir un bug,
  sin corregir manualmente el SQL para declarar éxito.

### DB-GEN-07
- Tipo: Borde.
- Escenario: SELECT generado para una palabra reservada.
- Datos de entrada concretos: tabla "select", columna id y fila id 8.
  Repetir en los tres motores.
- Pasos de ejecución:
  1. Crear la tabla select con el nombre delimitado según el motor,
     previa eliminación de esa tabla de pruebas si existe.
  2. Insertar la fila 8 con el nombre delimitado.
  3. Generar `g.generarSelect("select", List.of("id"))` e imprimirlo.
  4. Ejecutar la salida sin modificarla y registrar resultado o error.
- Resultado esperado verificable: recuperar id 8 sin error de sintaxis.
  Si el nombre sin delimitación produce error, registrar Falla y bug;
  no tratar esa limitación como una prueba superada.

### DB-GEN-08
- Tipo: Borde.
- Escenario: CREATE TABLE conserva identificadores especiales.
- Datos de entrada concretos: tabla "detalle ventas" con columna
  "select" INTEGER; repetir en SQLite, MySQL y PostgreSQL.
- Pasos de ejecución:
  1. Crear esa tabla usando delimitación propia del motor, eliminando
     previamente las tablas de pruebas detalle ventas y detalle ventas origen.
  2. Generar el DDL con
     `GeneradorCreateTable.generar("detalle ventas", cfg, dao, motor)`.
  3. Imprimir el DDL y verificar la delimitación de tabla y columna.
  4. Renombrar la tabla original a "detalle ventas origen", usando
     identificadores delimitados según el motor.
  5. Ejecutar el DDL sin editarlo.
  6. Insertar 9 en la columna select y consultarlo con nombres delimitados.
- Resultado esperado verificable: creación correcta y valor 9 recuperado;
  se conservan los nombres con espacio y palabra reservada.

### DB-GEN-09
- Tipo: Inválido.
- Escenario: nombre de tabla nulo, vacío o formado por espacios.
- Datos de entrada concretos: null, "" y "   "; columnas [id].
- Pasos de ejecución:
  1. Invocar generarSelect con cada valor de tabla.
  2. Repetir con generarInsert, generarUpdate usando PK id y
     generarDelete usando PK id.
  3. Capturar el tipo y mensaje de cada excepción.
- Resultado esperado verificable: cada invocación lanza
  IllegalArgumentException; no se obtiene una sentencia para ejecutar.
  El mensaje indica que el nombre de la tabla no puede ser nulo ni vacío.

### DB-GEN-10
- Tipo: Inválido.
- Escenario: lista de columnas inválida.
- Datos de entrada concretos: tabla productos; columnas null,
  List.of(), Arrays.asList("id", null), List.of("id", "") y
  List.of("id", "   ").
- Pasos de ejecución:
  1. Invocar generarSelect con cada lista.
  2. Repetir generarInsert y generarUpdate con PK id.
  3. Registrar el tipo y mensaje de cada excepción.
- Resultado esperado verificable: IllegalArgumentException en cada
  invocación; mensaje sobre lista nula/vacía o nombre de columna inválido.

### DB-GEN-11
- Tipo: Inválido.
- Escenario: UPDATE sin columna distinta de la PK.
- Datos de entrada concretos: productos; columnas [id]; PK id.
- Pasos de ejecución:
  1. Invocar `g.generarUpdate("productos", List.of("id"), "id")`.
  2. Registrar el tipo y mensaje de la excepción.
- Resultado esperado verificable: IllegalArgumentException con mensaje
  "Debe existir al menos una columna distinta de la clave primaria".

### DB-GEN-12
- Tipo: Inválido.
- Escenario: PK nula, vacía o formada por espacios.
- Datos de entrada concretos: productos; columnas [id, nombre];
  colPK null, "" y "   ".
- Pasos de ejecución:
  1. Invocar generarUpdate con cada PK.
  2. Invocar generarDelete con cada PK.
  3. Registrar el tipo y mensaje de cada excepción.
- Resultado esperado verificable: IllegalArgumentException;
  el mensaje indica que la clave primaria no puede ser nula ni vacía.

### DB-GEN-13
- Tipo: Inválido.
- Escenario: argumentos obligatorios inválidos en CREATE TABLE.
- Datos de entrada concretos: nombre null, "" o "   "; cfg null;
  dao null; motor null, variando solo un argumento por invocación.
- Pasos de ejecución:
  1. Con cfg, dao y motor válidos, invocar generar con cada nombre inválido.
  2. Con nombre productos, invocar generar con cfg null y resto válido.
  3. Repetir con dao null y luego con motor null.
  4. Registrar tipos y mensajes de las excepciones.
- Resultado esperado verificable: IllegalArgumentException específica
  para el argumento inválido; no se devuelve DDL ni se ejecuta SQL.

### DB-GEN-14
- Tipo: Inválido.
- Escenario: ingeniería inversa de una tabla inexistente.
- Datos de entrada concretos: tabla no_existe_db_gen_14; conexión válida.
- Pasos de ejecución:
  1. Verificar que no existe esa tabla en la base de pruebas.
  2. Invocar
     `GeneradorCreateTable.generar("no_existe_db_gen_14", cfg, dao, motor)`.
  3. Registrar el tipo y mensaje de la excepción.
- Resultado esperado verificable: SQLException indicando que la tabla
  no existe o no contiene columnas; no se obtiene un CREATE TABLE vacío.

Al terminar, cerrar st y db, salir de JShell con /exit y conservar
solo las evidencias autorizadas para el issue de ejecución.

## 4. Plantilla de registro de resultados

Copiar la tabla al informe y agregar una fila por caso y motor.
No completar resultados hasta ejecutar realmente cada variante.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |

Cada evidencia debe identificar ID, motor y commit probado, e incluir
SQL generado, parámetros cuando corresponda y resultado o error real.
Abrir un issue de tipo bug por cada fallo confirmado y enlazarlo en
la última columna, sin usar palabras clave de cierre.
