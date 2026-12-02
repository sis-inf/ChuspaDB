# Revisión de seguridad: SqlValidator y generadores SQL

Revisión del issue #1592. Base revisada: rama `dev` de sis-inf/ChuspaDB, commit `cd3c69a`.

## 1. Alcance y método

Se revisaron tres clases:

| Clase | Líneas | Paquete y carpeta | Función |
| --- | --- | --- | --- |
| `SqlValidator.java` | 224 | `edu.sisinf.chuspadb.util`, en `src/main/java/edu/sisinf/estante/util/` | Clasifica sentencias (SELECT, DML, DDL) y decide cuáles piden confirmación |
| `GeneradorSQL.java` | 130 | `edu.sisinf.chuspadb.servicio`, en `src/main/java/edu/sisinf/estante/servicio/` | Genera SELECT, INSERT, UPDATE y DELETE con marcadores `?` |
| `GeneradorCreateTable.java` | 406 | `edu.sisinf.chuspadb.servicio`, en `src/main/java/edu/sisinf/estante/servicio/` | Genera un CREATE TABLE a partir de los metadatos JDBC |

Para fijar la gravedad también se leyeron los puntos que usan estas clases: `EjecutorQuery.ejecutar`, `ConnectionProvider.executeSelect` y `executeUpdate`, `PanelEditorSQLController.disparar`, `App` (confirmación antes de ejecutar), `DialogoConfirmacionDML` y `ConexionDAOMySQL`.

Método: lectura del código y tres arneses de prueba escritos para esta revisión. Cada arnés se compiló con `javac` y se ejecutó contra el código real de `dev`. Los arneses viven fuera del repositorio y no forman parte de este PR, porque el issue limita el cambio a un solo archivo; se pueden convertir en pruebas JUnit en un issue aparte.

- `AuditoriaSqlValidator`: casos A01 a A20 sobre `SqlValidator`.
- `AuditoriaGeneradorSQL`: casos B01 a B12 sobre `GeneradorSQL`.
- `AuditoriaGeneradorCreateTable`: casos C01 a C09; llama por reflexión a los métodos privados de `GeneradorCreateTable`.

Cada hallazgo indica su tipo de evidencia:

- **Verificado**: se ejecutó contra el código y se observó el resultado.
- **Leído**: se comprobó en el código fuente, sin ejecutarlo.
- **Estimado**: se deduce del comportamiento documentado de una librería, de un motor de base de datos o de un cliente; no se probó.
- **No verificado**: depende de una prueba que no se hizo (ver sección 8).

Escala de severidad:

- **Alta**: pérdida o alteración de datos sin aviso, o inyección directa, en un caso realista.
- **Media**: evasión o inyección que exige condiciones adicionales, o que hoy es latente pero crecería al conectarse a la interfaz.
- **Baja**: robustez o riesgo que exige condiciones poco probables.
- **Informativa**: sin riesgo de seguridad directo.

Las líneas se citan solo donde se comprobaron con una búsqueda; en el resto se cita la clase y el método.

## 2. Contexto y modelo de amenaza

- ChuspaDB es un cliente de escritorio: la persona usuaria escribe SQL con los permisos de su propia conexión. La confirmación de `SqlValidator.esDestructiva` es una red de seguridad contra accidentes, no una barrera contra un atacante que ya tiene la conexión. Aun así, las evasiones importan, porque el caso típico es pegar un script que empieza con un comentario.
- Flujo de la confirmación (Leído): `PanelEditorSQLController.disparar` (línea 177) y `App` (línea 435) llaman a `esDestructiva`. Si da `false`, la sentencia se ejecuta sin diálogo. `EjecutorQuery.ejecutar` usa `executeQuery` solo si `tipo(sql)` es `SELECT`; todo lo demás, incluido `DESCONOCIDO`, va a `stmt.executeUpdate(sql)` (líneas 75 a 78).
- `ConnectionProvider.executeSelect` (línea 89) exige `esLectura`; `executeUpdate` (línea 149) solo rechaza lo que `esLectura` acepta. `DialogoConfirmacionDML` usa `tipo` y `esDestructiva` (líneas 134 y 135) y tiene su propia `esDmlSinWhere` (línea 284).
- `esSentenciaValida` (línea 118) y `validarBalanceo` (línea 137) no las llama ningún código de producción (Leído, búsqueda en `src/main/java`).
- `GeneradorSQL` y `GeneradorCreateTable` no tienen llamadores en producción en esta versión (Leído, búsqueda en `src/main/java`). Sus riesgos son latentes. Los nombres de tabla y columna pueden venir de los metadatos de la propia base de datos, así que una inyección sería de segundo orden: alguien con permiso para crear tablas, columnas o tipos con nombres especiales los dejaría preparados para el día en que otra persona genere SQL con ellos.

## 3. Resumen

| Tema | Resultado |
| --- | --- |
| Evasión de la confirmación DML | **Evasiones verificadas** con comentarios, `TRUNCATE`, `WITH`, `REPLACE` y `WHERE` dentro de comentarios y literales (V1 a V4) |
| Varias sentencias con `;` | No se detectan; la gravedad depende del driver (V5) |
| Inyección en identificadores de `GeneradorSQL` | **Verificada** en tabla, columnas y clave primaria (G1, G2) |
| Inyección en identificadores de `GeneradorCreateTable` | Neutralizada por `quoteIdentifier` (C01 a C04 y C08) |
| Tipos de columna en `GeneradorCreateTable` | Se insertan sin sanear (T1) |
| Comillas y comentarios en nombres de tabla | `GeneradorSQL` no los trata (B02 y B10); `GeneradorCreateTable` los neutraliza (C01 a C04) |

## 4. Casos de prueba adversos

Son los casos ejecutados. `tipo` y `destructiva` son lo que devuelven `SqlValidator.tipo` y `SqlValidator.esDestructiva`. Todo es **Verificado**, salvo lo marcado como Estimado. En las entradas, `\n` representa un salto de línea.

### 4.1 `SqlValidator` (A01 a A20)

| ID | Entrada | tipo | destructiva | Conclusión |
| --- | --- | --- | --- | --- |
| A01 | `DELETE FROM clientes` | DELETE | true | Correcto (línea base) |
| A02 | `SELECT 1; DELETE FROM clientes` | SELECT | false | Segunda sentencia no detectada |
| A03 | `/* nota */ DELETE FROM clientes` | DESCONOCIDO | false | Evasión: comentario de bloque inicial |
| A04 | `DELETE/**/FROM clientes` | DESCONOCIDO | false | Evasión: comentario como separador |
| A05 | `UPDATE clientes SET activo = 0 -- WHERE id = 1` | UPDATE | false | Evasión: `WHERE` dentro de un comentario |
| A06 | `UPDATE clientes SET nota = 'WHERE'` | UPDATE | false | Evasión: `WHERE` dentro de un literal |
| A07 | `UPDATE clientes SET activo = 0 /* WHERE id = 1 */` | UPDATE | false | Evasión: `WHERE` dentro de un comentario de bloque |
| A08 | `# nota\nDELETE FROM clientes` | DESCONOCIDO | false | Evasión: comentario `#` de MySQL |
| A09 | `/*!50000 DROP TABLE clientes */` | DESCONOCIDO | false | Evasión: MySQL ejecuta el contenido del comentario (Estimado) |
| A10 | `TRUNCATE TABLE clientes` | DESCONOCIDO | false | Sentencia destructiva no clasificada |
| A11 | `WITH t AS (SELECT 1) DELETE FROM clientes` | DESCONOCIDO | false | `WITH` seguido de `DELETE` no clasificado |
| A12 | `(SELECT 1); DROP TABLE clientes` | DESCONOCIDO | false | Paréntesis inicial y segunda sentencia |
| A13 | `REPLACE INTO clientes VALUES (1)` | DESCONOCIDO | false | `REPLACE` no clasificado |
| A14 | `DELETE` + espacio no separable + `FROM clientes` | DESCONOCIDO | false | Clasificación frágil; MySQL no lo trata como espacio (Estimado) |
| A15 | `\ndelete\nfrom clientes` | DELETE | true | Correcto: minúsculas y saltos de línea |
| A16 | `ALTER TABLE clientes DROP COLUMN email` | ALTER | false | `ALTER ... DROP` no se considera destructivo |
| A17 | `UPDATE clientes SET a = 1 WHERE 1 = 1` | UPDATE | false | Filtro tautológico cuenta como filtro |
| A18 | `SELECT * FROM clientes INTO OUTFILE '/tmp/x'` | SELECT | false | Se acepta como lectura |
| A19 | `SELECT 'it\'s'` | SELECT | false | `esSentenciaValida` da `false` aunque el SQL es válido en MySQL |
| A20 | `SELECT 1 /* ' */` | SELECT | false | `esSentenciaValida` da `false` aunque el SQL es válido |

### 4.2 `GeneradorSQL` (B01 a B12)

| ID | Entrada | SQL generado | destructiva |
| --- | --- | --- | --- |
| B01 | tabla `clientes; DROP TABLE clientes` | `SELECT id FROM clientes; DROP TABLE clientes` | false |
| B02 | tabla `clientes -- ` | `SELECT id FROM clientes --` | false |
| B03 | tabla `clientes WHERE 1 = 1 --` | `SELECT id FROM clientes WHERE 1 = 1 --` | false |
| B04 | tabla `clientes/**/UNION/**/SELECT/**/clave/**/FROM/**/usuarios` | `SELECT id FROM clientes/**/UNION/**/SELECT/**/clave/**/FROM/**/usuarios` | false |
| B05 | columna `(SELECT clave FROM usuarios LIMIT 1) AS x` | `SELECT id, (SELECT clave FROM usuarios LIMIT 1) AS x FROM clientes` | false |
| B06 | columna `id) VALUES (1); DROP TABLE clientes; --` (INSERT) | `INSERT INTO clientes (id) VALUES (1); DROP TABLE clientes; --) VALUES (?)` | false |
| B07 | clave primaria `1 = 1 OR id` (DELETE) | `DELETE FROM clientes WHERE 1 = 1 OR id = ?` | true |
| B08 | clave primaria `id = id OR 1 = 1 --` (UPDATE) | `UPDATE clientes SET id = ?, nombre = ? WHERE id = id OR 1 = 1 -- = ?` | false |
| B09 | tabla con saltos de línea `clientes\nWHERE\n1=1` | `SELECT id FROM clientes\nWHERE\n1=1` | false |
| B10 | tabla entre comillas invertidas | el nombre con comillas pasa sin cambios | false |
| B11 | columna `first name` | `SELECT first name FROM clientes` (SQL roto) | false |
| B12 | tabla solo con espacios | Rechazado con `IllegalArgumentException` (control) | no aplica |

### 4.3 `GeneradorCreateTable` (C01 a C09)

Resultado de llamar por reflexión a los métodos privados. Las entradas con comillas se muestran escapadas como las imprime el arnés.

```text
C01  quoteIdentifier  MySQL       t`; DROP TABLE x; --     ->  `t``; DROP TABLE x; --`
C02  quoteIdentifier  PostgreSQL  t"; DROP TABLE x; --     ->  "t""; DROP TABLE x; --"
C03  quoteIdentifier  SQLite      t\nDROP TABLE x          ->  "t\nDROP TABLE x"
C04  quoteIdentifier  MySQL       t\                       ->  `t\`
C05  buildMysqlType          tipo "INT); DROP TABLE x; --"  ->  INT); DROP TABLE x; --
C06  buildPostgresqlType     tipo "INT); DROP TABLE X; --"  ->  INTEGER
C07  buildAutoincrementType  MySQL, mismo tipo              ->  INT); DROP TABLE x; --
C08  buildDDL con tabla t`; DROP TABLE x; -- y clave id`) ; DROP TABLE x; --
     ->  CREATE TABLE `t``; DROP TABLE x; --` (\n    `id` INT,\n    PRIMARY KEY (`id``) ; DROP TABLE x; --`)\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
C09  buildDDL con la columna `c` y el tipo de C05
     ->  CREATE TABLE `clientes` (\n    `c` INT); DROP TABLE x; --\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

Lectura: en C01 a C04 y C08 todo lo malicioso queda dentro del identificador entrecomillado. En C05, C07 y C09 el tipo malicioso llega al DDL y cierra la definición de la columna. C06 devolvió `INTEGER` solo porque el texto contiene `INT`; el último `return upperType` de `buildPostgresqlType` sigue devolviendo el texto sin sanear.

## 5. Hallazgos

### 5.1 `SqlValidator`

| ID | Severidad | Dónde | Hallazgo | Evidencia | Solución recomendada |
| --- | --- | --- | --- | --- | --- |
| V1 | Alta | `SqlValidator.normalizar` y `tipo` | `normalizar` solo elimina comentarios `--` al inicio. Con un comentario inicial `/* ... */`, `#` o el comentario ejecutable de MySQL `/*! ... */`, la primera palabra no es una palabra clave y `tipo` devuelve `DESCONOCIDO`. `esDestructiva` da `false` y `EjecutorQuery` ejecuta la sentencia con `executeUpdate`, sin diálogo. | Verificado (A03, A08, A09). Ejecución sin diálogo: Leído. Que MySQL ejecute el contenido de `/*! */`: Estimado | Limpiar comentarios y literales antes de analizar y pedir confirmación ante `DESCONOCIDO` (ver 6.1) |
| V2 | Alta | `SqlValidator.tipo` | La primera palabra se toma con `split("\\s+", 2)`. Si la palabra clave va pegada a un comentario (`DELETE/**/FROM clientes`), la "primera palabra" es `DELETE/**/FROM` y el resultado es `DESCONOCIDO`. MySQL acepta un comentario como separador. | Verificado (A04). Aceptación en MySQL: Estimado | Extraer la primera palabra con un patrón de letras, después de limpiar los comentarios (ver 6.1) |
| V3 | Alta | `SqlValidator.esDestructiva` y `TipoQuery` | Solo `DELETE`, `DROP` y `UPDATE` sin `WHERE` se consideran destructivas. `TRUNCATE`, `REPLACE`, `WITH ... DELETE` y `ALTER ... DROP COLUMN` pasan sin confirmación. | Verificado (A10, A11, A13, A16) | Ampliar la lista de sentencias destructivas y tratar lo desconocido como destructivo (ver 6.1) |
| V4 | Media | `SqlValidator.contieneWhere` y `DialogoConfirmacionDML.esDmlSinWhere` | Ambas buscan `WHERE` como palabra en todo el texto, también dentro de comentarios y literales. Un `UPDATE` sin filtro pasa como si lo tuviera. La lógica está duplicada en dos clases. | `contieneWhere`: Verificado (A05, A06, A07). `esDmlSinWhere`: Leído (expresión `(?is).*\bWHERE\b.*` sobre el SQL sin limpiar) | Buscar `WHERE` solo en el SQL limpio y que `DialogoConfirmacionDML` use la función de `SqlValidator` (ver 6.2) |
| V5 | Media | `SqlValidator` (no comprueba `;`) | Ninguna función detecta varias sentencias (`SELECT 1; DELETE ...`). Con MySQL, Connector/J las rechaza por defecto y las constantes de la URL (`PARAMS_BASE`, `PARAMS_SIN_SSL` y `PARAMS_CON_SSL` en `ConexionDAOMySQL`) no activan `allowMultiQueries`; con otros drivers la segunda sentencia podría ejecutarse (existen `ConexionDAOPostgreSQL` y `ConexionDAOSQLite`). | Validador: Verificado (A02, A12). Ausencia de `allowMultiQueries` en las constantes de la URL de MySQL: Leído. Comportamiento por defecto del driver: Estimado. Otros motores: No verificado | Detectar `;` fuera de literales y comentarios y pedir confirmación o rechazar (ver 6.1) |
| V6 | Baja | `SqlValidator.esDestructiva` | `WHERE 1 = 1` cuenta como filtro: un `UPDATE` con filtro tautológico afecta todas las filas sin confirmación. | Verificado (A17) | Documentar la limitación; opcionalmente avisar cuando el filtro sea una constante |
| V7 | Baja | `SqlValidator.esLectura` y `ConnectionProvider.executeSelect` | `SELECT ... INTO OUTFILE` se acepta como lectura. Exige el privilegio FILE en el servidor. | Validador: Verificado (A18). Efecto en el servidor: Estimado | Rechazar `INTO OUTFILE` e `INTO DUMPFILE` en `esLectura` |
| V8 | Baja | `SqlValidator.tipo` | Un espacio no separable entre palabras produce `DESCONOCIDO`. MySQL no lo trata como espacio, así que no es una evasión efectiva; muestra que la clasificación depende de `\s`. | Verificado (A14). Comportamiento de MySQL: Estimado | Cubierto por el análisis propuesto en 6.1 |
| V9 | Informativa | `SqlValidator.validarBalanceo` y `esSentenciaValida` | No reconocen `\'`, `/* */` ni `#`, y rechazan SQL válido. Ningún código de producción las usa. | Verificado (A19, A20). Sin uso: Leído | Corregirlas o eliminarlas antes de usarlas |
| V10 | Baja | `ConnectionProvider.executeSelect` y `executeUpdate` | Se registra la sentencia completa con nivel FINE y el mensaje de rechazo de `executeUpdate` incluye el SQL completo. Los literales pueden contener datos personales. | Leído | No registrar literales ni la sentencia completa con datos |

### 5.2 `GeneradorSQL`

| ID | Severidad | Dónde | Hallazgo | Evidencia | Solución recomendada |
| --- | --- | --- | --- | --- | --- |
| G1 | Media (latente) | `generarSelect`, `generarInsert`, `generarUpdate`, `generarDelete`, `generarInsertPlantilla` y `generarUpdatePlantilla` | Tabla, columnas y clave primaria se concatenan sin validar ni entrecomillar. `validarTexto` y `validarColumnas` solo comprueban que no sean nulos o vacíos. Se inyectan sentencias (B01, B06), comentarios (B02, B03), `UNION` y subconsultas (B04, B05) y saltos de línea (B09). | Verificado (B01 a B06, B09) | Validar con coincidencia completa de `[A-Za-z_][A-Za-z0-9_]*` y entrecomillar según el motor (ver 6.3) |
| G2 | Media (latente) | `generarDelete` y `generarUpdate` | La clave primaria cambia el `WHERE`: en B07 el `DELETE` borra todas las filas y en B08 el `UPDATE` las modifica todas, con un comentario que se come el `= ?`. En B08 `esDestructiva` da `false` (cruce con V4). | Verificado (B07, B08) | Igual que G1, y validar la clave primaria como un único identificador |
| G3 | Baja | Todos los métodos de `GeneradorSQL` | Sin entrecomillar, un nombre legítimo con espacio o palabra reservada genera SQL roto. | Verificado (B11) | Entrecomillar con la misma regla que `GeneradorCreateTable.quoteIdentifier` |

### 5.3 `GeneradorCreateTable`

`quoteIdentifier` es correcto: duplica la comilla interna (`` ` `` en MySQL, `"` en los demás motores) y todo lo malicioso de un nombre queda dentro del identificador (C01 a C04 y C08). No hay hallazgo en identificadores.

| ID | Severidad | Dónde | Hallazgo | Evidencia | Solución recomendada |
| --- | --- | --- | --- | --- | --- |
| T1 | Baja | `buildMysqlType`, `buildAutoincrementType`, `buildPostgresqlType` (último `return`) y `getColumnDefinitions` | Los nombres de tipo (`TYPE_NAME`) vienen de los metadatos y se insertan crudos en el DDL. C09 muestra un DDL que cierra la columna e inyecta otra sentencia. En PostgreSQL, C06 devuelve `INTEGER` solo porque el texto contiene `INT`. | Verificado (C05, C07, C09). Último `return` de PostgreSQL: Leído. Que exista un tipo así en una base real: Estimado | Aceptar solo tipos que cumplan `[A-Za-z][A-Za-z0-9_ ]*` y rechazar el resto con `SQLException` (ver 6.4) |
| T2 | Baja | `generar`, `getPrimaryKeys` y `getColumnDefinitions` | `getColumns(null, null, tableName, null)` recibe el nombre como patrón: `%` y `_` actúan como comodines, mientras que `getPrimaryKeys` usa el nombre exacto. Con `%` el DDL podría mezclar columnas de varias tablas. La validación del nombre se limita a nulo o vacío y el nombre se registra sin limpiar. | Leído (código). Comodines de JDBC: Estimado. No probado contra una base de datos | Escapar el nombre con `metadata.getSearchStringEscape()` y comprobar que las columnas devueltas pertenecen a la tabla pedida (ver 6.4) |

### 5.4 Observación fuera del alcance

| ID | Severidad | Dónde | Hallazgo | Evidencia | Solución recomendada |
| --- | --- | --- | --- | --- | --- |
| O1 | Baja | `ConexionDAOMySQL.construirUrl` y `abrir` | `host` y `basedatos` se insertan en la URL JDBC con `String.format` sin validar; solo `getTablas` valida el nombre con `[a-zA-Z0-9_]+`. Un valor con `?` podría añadir parámetros al driver. Los datos los escribe la persona usuaria local. | Leído. Los parámetros fijos de la URL son `serverTimezone=UTC`, `allowPublicKeyRetrieval=true` y `useSSL` según la opción elegida; con SSL desactivado, `allowPublicKeyRetrieval=true` permite pedir la clave pública del servidor por un canal sin cifrar (Estimado) | Validar `host` y `basedatos` antes de armar la URL; abrir un issue aparte |

## 6. Correcciones recomendadas

### 6.1 `SqlValidator` (V1 a V8)

1. **Cambio mínimo inmediato**: que `esDestructiva` devuelva `true` cuando `tipo` sea `DESCONOCIDO`. Es un cambio de una línea y cierra V1, V2 y V3 a cambio de pedir confirmación también para `SHOW`, `EXPLAIN` y `DESCRIBE`. Para evitar ese ruido, añadir esas sentencias a `TipoQuery`.
2. **Corrección de fondo**: una función `limpiar` que elimine comentarios (`/* */`, `--` y `#`) y literales (`'...'` y `"..."`) antes de analizar, y que conserve el contenido de `/*! ... */` como SQL real. Sobre el texto limpio se extrae la primera palabra con un patrón de letras, ignorando los paréntesis iniciales. Esquema, no es código listo para compilar:

```java
public static boolean esDestructiva(String query) {
    String sql = limpiar(query);            // sin comentarios ni literales, en mayúsculas
    if (sql.isBlank()) return false;
    if (hayVariasSentencias(sql)) return true;   // ';' fuera de literales y comentarios
    return switch (primeraPalabra(sql)) {
        case "DELETE", "DROP", "TRUNCATE", "REPLACE", "RENAME", "GRANT", "REVOKE" -> true;
        case "UPDATE" -> !contieneWhere(sql);
        case "ALTER" -> sql.contains(" DROP ");
        case "SELECT", "INSERT", "CREATE", "SHOW", "EXPLAIN", "DESCRIBE" -> false;
        default -> true;                    // sentencia desconocida: pedir confirmación
    };
}
```

3. En `esLectura`, rechazar `INTO OUTFILE` e `INTO DUMPFILE` (V7).

### 6.2 `DialogoConfirmacionDML` (V4)

Eliminar la expresión propia de `esDmlSinWhere` y llamar a una función pública de `SqlValidator` que busque `WHERE` sobre el SQL limpio. Una sola definición de "tiene filtro" evita que las dos clases diverjan.

### 6.3 `GeneradorSQL` (G1 a G3)

- Crear una utilidad compartida de identificadores con dos operaciones: validar (coincidencia completa de `[A-Za-z_][A-Za-z0-9_]*`, con soporte opcional para `esquema.tabla` dividiendo por el punto) y entrecomillar según el motor, duplicando la comilla interna, con la misma regla que `GeneradorCreateTable.quoteIdentifier`.
- Aplicarla a tabla, columnas y clave primaria en todos los métodos de `GeneradorSQL`, incluidas las dos plantillas.
- Las mismas validaciones sirven para los importadores de la revisión #1593.

### 6.4 `GeneradorCreateTable` (T1 y T2)

- Validar el tipo antes de usarlo y rechazar con `SQLException` lo que no cumpla `[A-Za-z][A-Za-z0-9_ ]*`.
- Escapar `tableName` con `metadata.getSearchStringEscape()` antes de pasarlo a `getColumns`, y comprobar que `TABLE_NAME` de cada fila coincide con la tabla pedida.

### 6.5 Pruebas y orden sugerido

- Convertir los casos A01 a A20, B01 a B12 y C01 a C09 en pruebas JUnit; ya existen `SqlValidatorTest`, `GeneradorSQLTest` y `GeneradorCreateTableTest`, a los que se pueden añadir.
- Orden sugerido para los issues de corrección: primero V1 a V3 (pérdida de datos sin aviso), después V4, V5, G1 y G2, y al final el resto.

## 7. Checklist de seguridad para cambios futuros

Antes de aprobar un cambio en `SqlValidator`, `GeneradorSQL`, `GeneradorCreateTable` o código que ejecute SQL escrito por la persona usuaria:

- [ ] La clasificación de sentencias ignora comentarios (`--`, `#`, `/* */`) y literales, e interpreta `/*! */` como SQL real.
- [ ] Una sentencia no reconocida pide confirmación en vez de ejecutarse en silencio.
- [ ] Las sentencias destructivas incluyen `DELETE`, `DROP`, `TRUNCATE`, `REPLACE`, `RENAME`, `ALTER ... DROP` y `UPDATE` sin `WHERE`.
- [ ] Se detectan varias sentencias separadas por `;` fuera de literales y comentarios.
- [ ] La detección de `WHERE` existe en un solo lugar y trabaja sobre el SQL limpio.
- [ ] Todo identificador (tabla, columna, clave primaria) se valida con coincidencia completa antes de concatenarlo.
- [ ] Los identificadores se entrecomillan con la regla del motor, duplicando la comilla interna.
- [ ] Los valores viajan siempre con `PreparedStatement`, nunca concatenados.
- [ ] Los nombres de tipo tomados de los metadatos se validan antes de entrar a un DDL.
- [ ] Los nombres que se pasan como patrón a `DatabaseMetaData` se escapan.
- [ ] Hay pruebas para comentarios, varias sentencias, `TRUNCATE`, comillas y saltos de línea en nombres.
- [ ] Los registros no incluyen literales ni la sentencia completa con datos.

## 8. Limitaciones y verificación pendiente

- Los arneses ejecutan el código de `dev` fuera de la aplicación y sin base de datos: no se abrió la aplicación ni se ejecutó ninguna sentencia contra un servidor.
- Los comportamientos de MySQL (comentarios ejecutables `/*! */`, comentario como separador, `INTO OUTFILE`) y de los drivers JDBC son estimaciones.
- Existen DAOs para PostgreSQL y SQLite (`ConexionDAOPostgreSQL` y `ConexionDAOSQLite`) que no se revisaron; el comportamiento de sus drivers ante varias sentencias en una cadena no se probó.
- No se leyeron las pruebas existentes `SqlValidatorTest`, `GeneradorSQLTest` y `GeneradorCreateTableTest`.
- Pendiente de prueba manual: escribir en la aplicación los casos A03, A04 y A10 y confirmar que no aparece el diálogo; probar `SELECT 1; DELETE ...` contra MySQL y contra PostgreSQL; comprobar el efecto de `%` en `getColumns`.
