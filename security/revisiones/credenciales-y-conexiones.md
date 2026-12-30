# Revisión de seguridad: persistencia de credenciales y enmascaramiento en logs

- **Issue:** #1591
- **Commit auditado:** `7b39aa5` (`upstream/dev`)
- **Fecha:** 2026-12-02
- **Autor:** jhas-ct
- **Alcance:** almacenamiento en disco, memoria, `toString()` y mensajes de error/logs de las credenciales de conexión.

## 1. Alcance y método

Archivos revisados (los fuentes declaran el paquete `edu.sisinf.chuspadb.*`, pero la ruta física es `src/main/java/edu/sisinf/estante/<paquete>/`):

- `modelo/Conexion.java`, `dao/RepositorioConexionesJSON.java`, `core/ConnectionProvider.java`.
- Controladores de conexión: `dao/ConexionDAOMySQL.java`, `dao/ConexionDAOPostgreSQL.java`, `dao/ConexionDAOSQLite.java`, `controller/DialogoNuevaConexionController.java`.
- Soporte: `config/DBConfig.java`, `config/ConfiguracionApp.java`, `core/ErrorConexion.java`, `src/main/resources/logback.xml`.
- Consumidores de errores: `controller/PanelArbolConexionesController.java`, `controller/BarraEstadoController.java`, `controller/VentanaPrincipalController.java`, `controller/PanelResultadoQueryController.java`.

Método: lectura con numeración de líneas y un arnés ejecutado fuera del repositorio (no se versiona; el issue prohíbe tocar otros archivos) contra las clases reales `Conexion`, `RepositorioConexionesJSON`, `ErrorConexion` y `ErrorPersistencia`, con Jackson 2.22.2, MySQL Connector/J 26.10.0 y PostgreSQL JDBC 42.7.0. Plataforma de las mediciones: Linux (WSL) con el umask habitual.

Columna **Estado** de los hallazgos:

- **Ejecutado:** reproducido con el arnés (sección 7).
- **Leído:** deducido del código, sin ejecutar.
- **Simulado:** el arnés usó una excepción ficticia.

Severidad: **Alta** = secreto recuperable sin esfuerzo por quien lea el archivo; **Media** = exposición condicionada al sistema, al driver o a un fallo; **Baja** = requiere condiciones poco habituales o expone solo metadatos; **Info** = observación.

## 2. Resumen de hallazgos

| ID | Severidad | Hallazgo | Estado |
|----|-----------|----------|--------|
| H1 | Alta | La contraseña se guarda en texto plano en `conexiones.json` | Ejecutado (A01) |
| H2 | Media | Archivo y directorio se crean con permisos por defecto; el código no los endurece | Ejecutado (A02, A03) y leído |
| H3 | Media | La escritura trunca el archivo en sitio (no atómica) | Ejecutado (A04) |
| H4 | Media | Los DAO concatenan `e.getMessage()` del driver en `ErrorConexion`/`ErrorQuery`, que llega a la UI y a los logs | Leído; A09 simulado; A10 y A11 reales sin secretos |
| H5 | Baja | Un archivo mal formado hace que Jackson repita el valor en el mensaje de la causa; `VentanaPrincipalController:123` registra `ErrorPersistencia` con su stack trace | Ejecutado (A08) y leído |
| H6 | Baja | `ConnectionProvider` usa `java.util.logging` fuera de Logback: sin patrón, sin rotación y con URL y mensajes del driver en SEVERE/WARNING | Leído |
| H7 | Baja | URL, host y base de datos aparecen en logs (metadatos de topología) | Leído |
| H8 | Baja | La contraseña vive como `String` inmutable y se retiene en `ultimaConexion` de cada DAO | Ejecutado (A06) y leído |
| H9 | Info | Los datos de la app están repartidos en `~/.chuspadb/` (conexiones) y `~/.ChuspaDB/logs` (logs) | Leído |

Controles que ya funcionan (se conservan):

| ID | Control | Evidencia |
|----|---------|-----------|
| P1 | La contraseña se captura con `PasswordField` | `DialogoNuevaConexionController.java:41` |
| P2 | `toString()` omite la contraseña | `Conexion.java:117-128`, `ConexionTest.java:298`, A05 |
| P3 | `DBConfig` no registra el valor de la contraseña y no define `toString()` | `DBConfig.java:80`, `:85` |
| P4 | Jackson 2.22.2 no incluye el fuente del JSON en los errores de ubicación | A07 (`INCLUDE_SOURCE_IN_LOCATION` desactivado) |
| P5 | `ErrorConexion.obtenerDetalleCompleto()` omite el mensaje cuando la causa es `SQLException` | `ErrorConexion.java:38-43` |
| P6 | `ConexionDAOPostgreSQL.abrir` no concatena `e.getMessage()` en el mensaje lanzado | `ConexionDAOPostgreSQL.java:104-105` |
| P7 | `database.properties` está ignorado por Git | `.gitignore:34`, `:50` |
| P8 | Ningún `logger.*` recibe un objeto `Conexion` ni `DBConfig` como argumento | búsqueda por patrón (limitada) |
| P9 | Las URL JDBC se construyen sin usuario ni contraseña | `ConexionDAOMySQL.java:57`, `ConexionDAOPostgreSQL.java:124`, `ConexionDAOMySQLTest.java:227` |
| P10 | El diálogo de prueba de conexión traduce timeout, autorización y fallos de conexión a textos fijos | `DialogoNuevaConexionController.java:264-281` |

## 3. Almacenamiento en disco

### 3.1 Ubicación

`ConfiguracionApp.archivoConexiones()` (`ConfiguracionApp.java:83-85`) resuelve `conexiones.json` dentro de `directorioHome()` (`:54-74`):

- Modo normal: `<user.home>/.chuspadb/` (`:36`, `:67`).
- Modo portable (`portable.flag` junto al JAR, `:55-58`): `<directorio del JAR>/.chuspadb/`. Las credenciales quedan fuera del home del usuario, posiblemente en una carpeta compartida o en un medio extraíble.

El directorio se crea con `Files.createDirectories(home)` (`:124`) y, desde el repositorio, con `mkdirs()` (`RepositorioConexionesJSON.java:114`), ambos sin atributos de permisos.

### 3.2 Contenido (H1)

`Conexion` expone `getPassword()` público (`Conexion.java:60`) y no tiene anotaciones de Jackson. `RepositorioConexionesJSON` usa un `ObjectMapper` sin personalizar (`:30-31`) y escribe con `writeValue` (`:116`). Resultado medido (A01): el archivo contiene `"password" : "<valor en claro>"`, indentado y legible. `RepositorioConexionesJSONTest.java:62` confirma el viaje de ida y vuelta del valor en claro.

### 3.3 Permisos (H2)

Medido en A02 y A03: archivo `rw-r--r--` y directorio `rwxr-xr-x`. No hay ninguna referencia a `PosixFilePermission`, `setReadable` ni `setWritable` en `src/main/java`. En la máquina de prueba el home del usuario es `drwxr-x---`, lo que mitiga la lectura por otros usuarios; con un home `755`, o en modo portable, el archivo sería legible por cualquier usuario local. En Windows no se midió.

### 3.4 Escritura (H3)

`persistir` (`RepositorioConexionesJSON.java:110-120`) llama a `writeValue` sobre el archivo final: el inode no cambia (A04), es decir, el archivo se trunca y se reescribe en sitio. Un cierre abrupto, un disco lleno o una excepción de serialización a mitad de escritura dejan un JSON incompleto y se pierden todas las conexiones (consecuencia deducida del código, no provocada). Además, `guardar`, `actualizar` y `eliminar` hacen lectura-modificación-escritura sin bloqueo (`:75-77`, `:83-96`, `:101-107`): dos instancias de la aplicación pueden pisarse entre sí.

### 3.5 Archivos de ejemplo y configuración

- `src/main/resources/database.properties.example` trae `db.password=` vacío y `database.properties` está en `.gitignore` (P7).
- `examples/conexiones-ejemplo.json` usa las claves `tipo`, `archivo` y `baseDatos`, que no existen en `Conexion` (`tipoMotor`, `basedatos`). Por lectura, cargarlo con `listar()` fallaría con `ErrorPersistencia` (no ejecutado). No es un problema de credenciales, pero conviene corregirlo en otro issue.
- `.gitignore` no excluye `conexiones.json`, `.env` ni `logs/`. No es un riesgo en el uso normal (el archivo vive en el home), pero sí en modo portable ejecutado desde el árbol del repositorio.

## 4. Memoria (H8)

- La contraseña es un `String` inmutable en `Conexion.java:19` y `DBConfig.java:17`; no puede borrarse tras usarse. El copiado de `DialogoNuevaConexionController.java:142` (`getText()`) y `:205` (pasarla a `DBConfig`) multiplica las referencias. `DriverManager.getConnection` exige `String`, por lo que usar `char[]` no elimina el problema.
- `Conexion.copiar()` (`Conexion.java:151`) no duplica los caracteres: la copia comparte la misma referencia (A06).
- Los tres DAO guardan la `Conexion` completa en `ultimaConexion` (`ConexionDAOMySQL.java:84`, `ConexionDAOPostgreSQL.java:97`, `ConexionDAOSQLite.java:81`) durante toda la vida del DAO, y `getTablas` vuelve a abrir una conexión nueva con esa contraseña (`ConexionDAOMySQL.java:116`, `ConexionDAOPostgreSQL.java:131-135`) en lugar de reutilizar la `Connection` ya abierta.

## 5. `toString()` y serialización accidental

- `Conexion.toString()` (`Conexion.java:117-128`) incluye id, nombre, host, puerto, base, usuario, motor y SSL, pero no la contraseña (A05; P2). `DBConfig` no define `toString()`, así que el de `Object` no expone sus campos.
- Riesgo residual: al ser `getPassword()` un getter público sin `@JsonIgnore`, cualquier nuevo `ObjectMapper` que serialice una `Conexion` (exportar, depurar, enviar a otra capa) incluirá la contraseña. La protección actual depende de que nadie lo haga.

## 6. Mensajes de error y logs

### 6.1 Cómo se registra

- El código de la aplicación usa SLF4J con Logback (`logback.xml`): consola desde WARN (`:12-14`), archivo con rotación (`:21-32`), raíz en INFO (`:42`) y `edu.sisinf.chuspadb` en INFO (`:35`). Con esta configuración los DEBUG de `DBConfig` (`:34`, `:58`) y `ErrorConexion` (`:16`, `:21-22`) no se emiten.
- `ConnectionProvider` usa `java.util.logging` (`ConnectionProvider.java:24`). No hay `SLF4JBridgeHandler`, `jul-to-slf4j` ni `logging.properties` en `src` ni en `pom.xml` (búsqueda sin resultados), de modo que rigen los valores por defecto del JDK: `ConsoleHandler` hacia stderr y nivel INFO. Por tanto sus SEVERE y WARNING salen por stderr, sin patrón ni rotación de Logback, y sus FINE (`:45`, `:95`, `:156`) no se emiten salvo que alguien configure JUL.
- El patrón de Logback (`logback.xml:7-8`) no aplica ningún enmascarado.

### 6.2 Puntos de exposición

| Punto | Qué expone | Destino |
|-------|-----------|---------|
| `ConnectionProvider.java:64` | URL JDBC completa (sin credenciales cuando la arma un DAO) | JUL SEVERE, stderr |
| `ConnectionProvider.java:126`, `:169` | `e.getMessage()` del driver | JUL WARNING, stderr |
| `ConnectionProvider.java:127`, `:171` | `e.getMessage()` dentro de `ErrorQuery` | propagado a UI y logs |
| `ConnectionProvider.java:95`, `:156` | SQL completo (puede contener datos) | JUL FINE (apagado por defecto) |
| `DBConfig.java:34`, `:54`, `:58` | URL JDBC; en `:54`, la URL inválida tal como se recibió | DEBUG y WARN (Logback) |
| `ConexionDAOMySQL.java:87-88`, `:124` | host, base y excepción completa con stack trace | ERROR (Logback) |
| `ConexionDAOMySQL.java:89-90`, `:125-126` | `e.getMessage()` dentro de `ErrorConexion` | propagado |
| `ConexionDAOPostgreSQL.java:100-103`, `:138-140` | host, SQLState y excepción completa | ERROR (Logback) |
| `ConexionDAOPostgreSQL.java:188` | `e.getMessage()` y excepción al logger (solo se leyó la línea) | ERROR (Logback) |
| `ConexionDAOSQLite.java:86`, `:112` | ruta del `.db` y `e.getMessage()` en `ErrorConexion` | propagado |
| `ErrorConexion.java:21-22` | `cause.getMessage()` | DEBUG (apagado por defecto) |
| `ErrorConexion.java:44-46` | `cause.getMessage()` en la rama genérica de `obtenerDetalleCompleto()` | texto devuelto |
| `PanelArbolConexionesController.java:219-229` | mensaje raíz y excepción al log; mensaje raíz en el nodo del árbol (`:221`, `:225`, `:229`) vía `obtenerMensaje` (`:279-283`, devuelve `getMessage()` sin filtrar) | ERROR y UI |
| `BarraEstadoController.java:150`, `:153`, `:156-159`, `:241-249` | mensaje y excepción al log; la barra de estado muestra el resultado de `extraerMensajeLimpio` (`:151`, `:154`), que devuelve `error.getMessage()` o el de la causa raíz sin filtrar pese al nombre, y `sqlEx.getMessage()` en `:158-159` | ERROR y UI |
| `DialogoNuevaConexionController.java:234-237`, `:254-285` | `describirErrorConexion` localiza la primera `SQLException` de la cadena (`:257-259`); para timeout, autorización (SQLState 28), fallo transitorio y conexión (SQLState 08) devuelve textos fijos sin texto del driver (`:264-281`, ver P10); en el resto asigna `sql.getMessage()` a `mensaje` (`:283-285`; lo que sigue no se leyó). El resultado va a `etiquetaEstado` (`:249-252`) | UI |
| `VentanaPrincipalController.java:115`, `:119`, `:122-123`, `:127-128` | `ErrorQuery`, `ErrorConexion`, `ErrorPersistencia` y `SQLException` se registran con mensaje y stack trace; en `:123` el stack trace de un `ErrorPersistencia` incluiría el mensaje de la causa de Jackson (ver A08; no se trazó qué llamadores del repositorio llegan a este manejador). El texto mostrado al usuario sale de `extraerMensaje` (`:117`, `:121`, `:125`, `:130`; cuerpo no leído) | ERROR (Logback) y UI |
| `PanelResultadoQueryController.java:214-215`, `:239-240`, `:295-300` | ruta del archivo exportado y mensaje; el método de mensajes muestra `sqlEx.getMessage()` sin filtrar (`:295-297`) y, para `ErrorPersistencia`, el mensaje de la causa (`:299-300`). Aplica a exportaciones, no a `conexiones.json`; se anota porque el mismo patrón expondría A08 si se reutilizara | ERROR y UI |

### 6.3 Qué se verificó realmente

- A10 y A11: con los drivers reales y un fallo de red (`127.0.0.1:1`), los mensajes de MySQL y PostgreSQL no contienen usuario ni contraseña; PostgreSQL muestra `host:puerto`.
- No se verificó el caso de credenciales incorrectas con un servidor real. El mensaje habitual de MySQL para ese caso incluye el usuario, el host y la indicación `using password: YES`, pero no el valor; es un comportamiento del driver que puede cambiar entre versiones. Las pruebas existentes `ConexionDAOMySQLTest.java:483-487` esperan que el mensaje incluya host y el motivo `Access denied`.
- El defecto de H4 es de diseño: el mensaje se construye con texto del driver sin filtrarlo (A09, simulado: una excepción que trae la contraseña se propaga íntegra, y `obtenerDetalleCompleto()` no la limpia).

## 7. Evidencia ejecutada

Todas las mediciones se hicieron sobre `7b39aa5`, con una contraseña de prueba conocida (`S3cr3t-Prueba-123`) y un directorio temporal.

| Caso | Qué se probó | Resultado |
|------|--------------|-----------|
| A01 | `guardar()` y lectura del archivo | contiene la contraseña en claro |
| A02 | permisos del archivo | `rw-r--r--` |
| A03 | permisos del directorio creado por `mkdirs` | `rwxr-xr-x` |
| A04 | inode antes y después de `persistir()` | idéntico: truncado en sitio |
| A05 | `Conexion.toString()` | no contiene la contraseña |
| A06 | `copiar()` | misma referencia `String`; `toString()` de la copia limpio |
| A07 | JSON truncado que contiene la contraseña | mensaje, cadena de causas y stack trace limpios (fuente redactada por Jackson) |
| A08 | contraseña mal ubicada en un campo numérico | mensaje de `ErrorPersistencia` limpio, pero la causa (`InvalidFormatException`) y el stack trace contienen el valor |
| A09 | simulado: mensaje armado como `ConexionDAOMySQL.java:89-90` con una `SQLException` ficticia | `getMessage()` y `obtenerDetalleCompleto()` contienen la contraseña |
| A10 | MySQL real, conexión rechazada | mensaje, causas y stack trace limpios |
| A11 | PostgreSQL real, conexión rechazada | mensaje, causas y stack trace limpios; muestra `host:puerto` |

## 8. Remediaciones propuestas

Orden de prioridad. Los fragmentos son esquemas ilustrativos, no compilados.

**R1 (H1, Alta): cifrar el campo `password` al persistir.** Aplicar el esquema de `docs/politica-cifrado-credenciales.md` (PBKDF2WithHmacSHA256 y AES/GCM/NoPadding, con salt e IV aleatorios por registro, formato JSON versionado). Implementarlo con un `JsonSerializer`/`JsonDeserializer` propio sobre el campo, para no cambiar el modelo ni la API de `Conexion`. Al leer un archivo legado con la contraseña en claro, migrarlo reescribiéndolo cifrado. Decisión pendiente en ese diseño: de dónde sale la clave (contraseña maestra o almacén del sistema); sin ella el cifrado solo ofuscaría.

**R2 (H2): permisos restrictivos al crear.** En `persistir`, directorio `rwx------` y archivo `rw-------` con `PosixFilePermissions`; capturar `UnsupportedOperationException` en sistemas no POSIX. En Windows, reducir la ACL al propietario con `AclFileAttributeView` o documentar que se hereda la del perfil de usuario. En modo portable, avisar al usuario de que las credenciales quedan junto al JAR.

**R3 (H3): escritura atómica.** Escribir a un temporal en el mismo directorio y reemplazar con `Files.move(..., ATOMIC_MOVE)`:

```java
Path destino = archivo.toPath().toAbsolutePath();
Path dir = destino.getParent();
Files.createDirectories(dir);
Path tmp = Files.createTempFile(dir, "conexiones", ".tmp");
try {
    objectMapper.writeValue(tmp.toFile(), conexiones);
    restringirPermisos(tmp);
    Files.move(tmp, destino, StandardCopyOption.ATOMIC_MOVE);
} finally {
    Files.deleteIfExists(tmp);
}
```

**R4 (H4): no propagar el texto del driver sin filtrarlo.** Construir los mensajes con el motivo del driver pero con los secretos redactados, y propagar una `SQLException` limpia en lugar de la original, conservando SQLState, código y traza:

```java
static SQLException sanear(SQLException e, String... secretos) {
    String msg = e.getMessage();
    for (String s : secretos) {
        if (s != null && !s.isBlank() && msg != null) msg = msg.replace(s, "****");
    }
    SQLException limpia = new SQLException(msg, e.getSQLState(), e.getErrorCode());
    limpia.setStackTrace(e.getStackTrace());
    return limpia;
}
```

Usarla en `ConexionDAOMySQL` (`:87-90`, `:124-126`), `ConexionDAOSQLite` (`:86`, `:112`) y `ConexionDAOPostgreSQL` (`:100-105`, `:138-140`, `:188`), y para el `ErrorQuery` de `ConnectionProvider` (`:127`, `:171`). El host y el motivo se mantienen, de modo que `ConexionDAOMySQLTest.java:483-487` sigue pasando. Alinear los DAO con P5 y P6: preferir SQLState y código. Al sanear en el origen, los consumidores (`BarraEstadoController.java:241-249`, `PanelArbolConexionesController.java:279-283`, `VentanaPrincipalController`) reciben mensajes ya limpios sin tocarlos.

**R5 (H5): no repetir valores del JSON en `ErrorPersistencia`.** En `RepositorioConexionesJSON.listar` (`:42-44`) capturar `JsonProcessingException` y lanzar `ErrorPersistencia` con la línea y columna (`getLocation()`) sin pasar la excepción original como causa.

**R6 (H6, H7): unificar el logging.** Instalar el puente `jul-to-slf4j` (`SLF4JBridgeHandler.removeHandlersForRootLogger()` y `install()`) al arrancar, de modo que `ConnectionProvider` pase por Logback; quitar `config.getUrl()` del SEVERE de `ConnectionProvider.java:64` o reducirlo a host y puerto; no registrar el SQL completo en `:95` y `:156` fuera de un nivel de depuración explícito. Como defensa en profundidad, enmascarar patrones `password=`/`pwd=` en el patrón de `logback.xml` con `%replace` sobre `%msg` y `%ex`, y validarlo con la prueba T-09 antes de adoptarlo; esto no cubre valores sueltos como A08, por eso R4 y R5 son la barrera principal.

**R7 (H8): reducir la retención en memoria.** Reutilizar la `Connection` abierta en `getTablas` en lugar de reconectar con la contraseña, y no conservar la `Conexion` completa en `ultimaConexion` (guardar solo lo necesario para la URL). Limitación: los `String` ya creados no pueden borrarse.

**R8 (H9): alinear directorios.** Decidir un único nombre de directorio (`.chuspadb` en `ConfiguracionApp.java:36` y `.ChuspaDB` en `logback.xml:5`) y aplicar los mismos permisos restrictivos al directorio de logs.

## 9. Pruebas de verificación

| ID | Prueba | Resultado esperado tras remediar | Cubre |
|----|--------|----------------------------------|-------|
| T-01 | Guardar una conexión con contraseña conocida y leer el archivo como texto | el archivo no contiene la contraseña | R1 |
| T-02 | Guardar, luego `listar()` | la contraseña se recupera intacta (ida y vuelta) | R1 |
| T-03 | Cargar un archivo legado en claro | `listar()` lo lee y el archivo queda reescrito cifrado | R1 |
| T-04 | `assumeTrue(POSIX)`: tras `guardar`, leer permisos | archivo `rw-------` y directorio `rwx------` | R2 |
| T-05 | Tras `guardar`, listar el directorio | no queda ningún `.tmp` | R3 |
| T-06 | Forzar un fallo de serialización en la segunda escritura | el archivo anterior sigue íntegro y legible | R3 |
| T-07 | `SQLException` ficticia con la contraseña en el mensaje, para los tres DAO (con `DriverManager` simulado como en `ConexionDAOMySQLTest`) | `ErrorConexion.getMessage()`, su cadena de causas y su stack trace no contienen la contraseña; el host y el motivo se conservan | R4 |
| T-08 | Archivo con la contraseña en un campo numérico | ni el mensaje, ni las causas, ni el stack trace de `ErrorPersistencia` contienen la contraseña | R5 |
| T-09 | `ListAppender` de Logback: registrar un mensaje con `password=secreto` y una excepción con el mismo texto | la salida formateada contiene `password=****` | R6 |
| T-10 | Capturar el `Handler` de JUL tras instalar el puente y provocar un error en `ConnectionProvider` | el registro llega a Logback sin la URL completa | R6 |
| T-11 | Reflexión o `assertDoesNotThrow` sobre `Conexion.toString()` (ya existe en `ConexionTest.java:298`) | no contiene la contraseña | P2 |
| T-12 | Búsqueda en CI de `logger.*(...conexion...)` y de `getPassword()` en cadenas concatenadas | sin coincidencias | regresión |

Comprobación manual de referencia (Linux):

```bash
stat -c '%a %U:%G %n' ~/.chuspadb ~/.chuspadb/conexiones.json   # esperado: 700 y 600
grep -c 'password' ~/.chuspadb/conexiones.json                  # el valor no debe aparecer en claro
```

## 10. Limitaciones

- No se midieron permisos ni ACL en Windows, ni el modo portable ejecutado desde un JAR.
- No se probó el caso de credenciales incorrectas contra un servidor real; el comportamiento descrito para ese mensaje es el documentado por los drivers y puede variar por versión.
- A09 usa una excepción simulada; A10 y A11 solo cubren fallos de red.
- No se leyó lo que sigue a `DialogoNuevaConexionController.java:285` (uso final de `mensaje`), el cuerpo de `VentanaPrincipalController.extraerMensaje` ni el origen de los errores que llegan a `VentanaPrincipalController`.
- La búsqueda de P8 es por patrón y no detecta registros construidos por concatenación.
- Los números de línea corresponden a `7b39aa5` y pueden desplazarse con cambios posteriores en `dev`.

## 11. Checklist para cambios futuros en credenciales y conexiones

- [ ] Ningún campo con contraseña se escribe a disco sin cifrar.
- [ ] Cualquier archivo nuevo con credenciales se crea con permisos `600` (directorio `700`) o su equivalente en Windows.
- [ ] La escritura de archivos de credenciales es atómica.
- [ ] `toString()`, `equals()` y `hashCode()` de las clases con credenciales no incluyen la contraseña.
- [ ] Ningún `logger.*` recibe un objeto `Conexion` o `DBConfig` ni concatena una contraseña.
- [ ] Los mensajes de error construidos con `e.getMessage()` de un driver pasan por la función de saneado.
- [ ] Las excepciones con causa de Jackson sobre archivos de credenciales no se propagan con la causa original.
- [ ] Ninguna URL JDBC lleva usuario ni contraseña incrustados.
- [ ] Todo logging nuevo pasa por SLF4J/Logback, no por `java.util.logging`.
- [ ] Los ejemplos y plantillas (`examples/`, `*.example`) no contienen valores reales y coinciden con el modelo.
- [ ] Cada cambio en estas rutas añade o actualiza las pruebas T-01 a T-12 que le correspondan.
- [ ] Si cambia una dependencia de Jackson o de un driver JDBC, se repiten A07, A10 y A11.
