# Modelo de amenazas STRIDE — ChuspaDB

> Estado: versión 1 · Alcance: aplicación cliente de escritorio ChuspaDB
> Metodología: STRIDE (Spoofing, Tampering, Repudiation, Information disclosure, Denial of service, Elevation of privilege)
> Issue: #1590

## 1. Alcance, método y fuentes

ChuspaDB es un cliente de bases de datos que:

- Guarda perfiles de conexión (incluida la contraseña JDBC) en `conexiones.json`.
- Ejecuta SQL escrito por la persona usuaria y SQL producido por los generadores (`GeneradorSQL`, `GeneradorCreateTable`).
- Clasifica las sentencias con `SqlValidator` y pide confirmación antes de ejecutar las destructivas.
- Importa (CSV, JSON) y exporta (CSV, JSON, Excel) datos.

Fuera de alcance: seguridad del servidor de base de datos, del sistema operativo y de la red de la persona usuaria (se tratan como supuestos, sección 7).

La columna "Estado actual en el código" de la sección 6 se apoya en tres revisiones de código del propio proyecto, más búsquedas puntuales sobre `src/main`:

| Revisión | Tema | Commit auditado |
|----------|------|-----------------|
| `security/revisiones/validacion-dml-y-generadores.md` (#1592) | `SqlValidator`, `GeneradorSQL`, `GeneradorCreateTable` | `cd3c69a` |
| `security/revisiones/importadores-y-excel.md` (#1593) | Importadores y exportadores CSV/JSON/Excel | `cd3c69a` |
| `security/revisiones/credenciales-y-conexiones.md` (#1591, pendiente de fusión en `dev` al redactar este modelo) | Credenciales, `conexiones.json`, mensajes de error y logs | `7b39aa5` |

Los identificadores entre paréntesis (H1, V1, G1, S1, T1, O1…) remiten a los hallazgos de esas revisiones. Los números de línea y los resultados pueden cambiar con commits posteriores.

Valores del campo Estado: **Implementado**, **Parcial**, **No implementado**, **No verificado** (no se comprobó en el código; ver sección 8).

## 2. Activos

| ID | Activo | Descripción | Impacto si se compromete |
|----|--------|-------------|--------------------------|
| A1 | Credenciales JDBC | Usuario, contraseña y URL de cada conexión, guardadas en `conexiones.json` | Acceso no autorizado a bases de datos reales |
| A2 | Bases de datos conectadas | Datos y esquema accesibles desde la aplicación | Pérdida, filtración o corrupción de datos |
| A3 | Datos exportados | Archivos CSV, JSON y Excel generados | Filtración de información sensible |
| A4 | Archivos de importación | CSV y JSON aportados por terceros | Entrada de datos maliciosos o malformados |
| A5 | SQL ejecutado y generado | Consultas de la persona usuaria y salida de los generadores | Ejecución de operaciones no deseadas |
| A6 | Integridad de la aplicación | Dependencias (POI, Jackson, drivers JDBC), configuración y logs locales | Ejecución de código no confiable, fuga por logs |

## 3. Fronteras de confianza

| ID | Frontera | Qué cruza |
|----|----------|-----------|
| TB1 | Persona usuaria ↔ interfaz | SQL escrito a mano, datos del diálogo de conexión, parámetros de los generadores |
| TB2 | Aplicación ↔ sistema de archivos local | `conexiones.json` y directorio `.chuspadb`, exportaciones, logs |
| TB3 | Archivos externos ↔ importadores | CSV y JSON no confiables entran a la aplicación |
| TB4 | Texto SQL ↔ `SqlValidator` ↔ ejecución | El texto se convierte en operaciones sobre la base de datos |
| TB5 | Aplicación ↔ servidor de base de datos (JDBC) | Credenciales y datos viajan por la red |

```mermaid
flowchart LR
    U[Persona usuaria] -->|TB1| APP[ChuspaDB]
    APP <-->|TB2| FS[(conexiones.json, exportaciones, logs)]
    EXT[Archivos CSV / JSON] -->|TB3| APP
    APP -->|TB4: SqlValidator y confirmación| EXEC[Ejecución SQL]
    EXEC -->|TB5: JDBC| DB[(Base de datos)]
```

Datos de contexto que condicionan el riesgo:

- `conexiones.json` está en `<user.home>/.chuspadb/`, fuera del repositorio. En modo portable (`portable.flag` junto al JAR) queda junto al JAR, posiblemente en una carpeta compartida.
- `ImportadorCSV`, `ImportadorJSON`, `GeneradorSQL` y `GeneradorCreateTable` no tienen llamadores en producción en esta versión: sus riesgos son **latentes** y se activan cuando se conecten a la interfaz. Los exportadores y `SqlValidator` sí están en uso.

## 4. Amenazas STRIDE

### S — Spoofing (suplantación)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| S1 | Alguien con acceso al perfil edita `conexiones.json` para apuntar a un servidor falso que capture credenciales o devuelva datos manipulados | A1, A2 | TB2, TB5 |
| S2 | Conexión sin TLS: un intermediario puede suplantar al servidor (MITM) | A1, A2 | TB5 |

### T — Tampering (manipulación)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| T1 | Inyección SQL en `GeneradorSQL` mediante tabla, columnas o clave primaria sin validar (latente); tipos de columna sin sanear en `GeneradorCreateTable` | A2, A5 | TB1, TB4 |
| T2 | DML destructivo (`DELETE`, `UPDATE` sin `WHERE`, `DROP`, `TRUNCATE`) que evade la confirmación de `SqlValidator` | A2 | TB4 |
| T3 | Archivo de importación que corrompe tablas; inserción fila por fila sin transacción (latente) | A2, A4 | TB3 |
| T4 | Modificación de `conexiones.json` para alterar los parámetros de conexión | A1 | TB2 |
| T5 | Inyección de parámetros en la URL JDBC: `host` y `basedatos` se insertan sin validar (O1) | A1, A2 | TB1, TB5 |

### R — Repudiation (repudio)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| R1 | No hay bitácora de auditoría de las sentencias ejecutadas; no se puede reconstruir qué se cambió | A2, A5 | TB4 |
| R2 | Importaciones y exportaciones sin traza de origen, destino y momento | A3, A4 | TB2, TB3 |

### I — Information disclosure (divulgación de información)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| I1 | Contraseñas en texto plano en `conexiones.json` (H1), con permisos por defecto (H2); más grave en modo portable | A1 | TB2 |
| I2 | Credenciales, URL o SQL con datos en mensajes de error, UI y logs (H4 a H7, V10) | A1, A5 | TB1, TB2 |
| I3 | Exportaciones y logs creados con permisos por defecto en rutas elegidas por la persona usuaria | A3, A6 | TB2 |
| I4 | CSV con celdas que empiezan con `=`, `+`, `-`, `@`: se interpretan como fórmulas al abrirlas en una hoja de cálculo (S1 de #1593) | A3 | TB2 |
| I5 | XXE o zip-bomb al procesar `.xlsx` malicioso. **No explotable hoy**: el código solo escribe `.xlsx` | A4, A6 | TB3 |

### D — Denial of service (denegación de servicio)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| D1 | Importación de archivos grandes o patológicos (comilla sin cerrar en CSV, JSON enorme) agota la memoria; sin límites de tamaño, filas ni columnas (latente) | A4, A6 | TB3 |
| D2 | Consultas sin límite de filas ni timeout congelan la aplicación o saturan el servidor | A2 | TB4, TB5 |
| D3 | `conexiones.json` incompleto o malformado: la escritura en sitio puede truncarlo y se pierden todas las conexiones (H3) | A1, A6 | TB2 |
| D4 | Exportación a Excel de resultados grandes: `XSSFWorkbook` en memoria y sin validar límites de columnas ni de celda (S5 de #1593) | A3, A6 | TB2 |

### E — Elevation of privilege (elevación de privilegios)

| ID | Amenaza | Activo | Frontera |
|----|---------|--------|----------|
| E1 | Evasión de `SqlValidator`: comentarios iniciales, `TRUNCATE`, `WITH`, `REPLACE`, varias sentencias con `;` (V1 a V5) | A2, A5 | TB4 |
| E2 | Cuenta de base de datos con privilegios excesivos amplifica cualquier fallo anterior | A2 | TB5 |
| E3 | Deserialización de contenido importado: `ImportadorJSON` usa `readTree` (árbol), sin deserializar a clases | A6 | TB3 |
| E4 | Dependencias con vulnerabilidades conocidas (por ejemplo `poi-ooxml` 5.2.5, anterior a 5.4.0) | A6 | TB3, TB5 |

## 5. Análisis por componente clave

### 5.1 `conexiones.json`
Es el activo de mayor confidencialidad (I1) y de integridad (S1, T4). La contraseña se guarda en claro con `Jackson` y el archivo se crea con permisos por defecto (`rw-r--r--` medido en Linux). La escritura trunca el archivo en sitio, sin copia de respaldo (D3). `Conexion.toString()` omite la contraseña y las URL JDBC se construyen sin credenciales, lo que reduce la exposición en logs.

### 5.2 `SqlValidator`
Es el control principal de TB4, pero es una red de seguridad contra accidentes y no una barrera contra un atacante que ya tiene la conexión. Solo `DELETE`, `DROP` y `UPDATE` sin `WHERE` piden confirmación, y `EjecutorQuery` ejecuta con `executeUpdate` todo lo que no sea `SELECT`, incluido lo `DESCONOCIDO`. Las evasiones V1 a V5 se **verificaron ejecutando el código**.

### 5.3 `GeneradorSQL` y `GeneradorCreateTable`
`GeneradorSQL` concatena tabla, columnas y clave primaria sin validar ni entrecomillar (G1, G2, verificado). `GeneradorCreateTable.quoteIdentifier` neutraliza los identificadores, pero los tipos de columna tomados de los metadatos se insertan crudos (T1 de #1592). Ninguno tiene llamadores en producción: riesgo latente, de segundo orden.

### 5.4 Importadores y exportadores
Los importadores usan `PreparedStatement` para los valores y validan los identificadores con coincidencia completa de expresión regular, pero no tienen límites de tamaño ni transacción, y no están conectados a la interfaz. Los exportadores sí están en uso: `ExportadorCSV` no neutraliza fórmulas (S1 de #1593, prioridad alta en esa revisión).

## 6. Mitigaciones

Severidad: **Alta / Media / Baja**, con la misma escala que las revisiones. Prioridad: 1 es lo más urgente.

| ID | Amenaza(s) | Control propuesto | Severidad | Estado actual en el código | Prioridad |
|----|-----------|-------------------|-----------|----------------------------|-----------|
| M1 | I1, S1, T4 | Cifrar la contraseña al persistir (esquema R1 de #1591); migrar archivos legados | Alta | **No implementado.** La contraseña se escribe en claro (H1, ejecutado) | 1 |
| M2 | T1 | `PreparedStatement` para valores y validación más entrecomillado de identificadores en los generadores | Media | **Parcial.** Importadores: `?` y `matches()` sobre `[A-Za-z_][A-Za-z0-9_]*`. `GeneradorSQL` concatena sin validar (G1, G2). `GeneradorCreateTable`: identificadores correctos, tipos sin sanear (T1). Generadores sin uso en producción | 2 |
| M3 | E1 | Analizar sentencias sobre SQL limpio (sin comentarios ni literales), tratar `DESCONOCIDO` como destructivo y detectar `;` | Alta | **Parcial.** Clasifica `DELETE`/`DROP`/`UPDATE`; evasiones verificadas con comentarios, `TRUNCATE`, `WITH`, `REPLACE` y `;` (V1 a V5) | 1 |
| M4 | T2 | Confirmación explícita para `DELETE`, `UPDATE` sin `WHERE`, `DROP`, `TRUNCATE`, `REPLACE`, `ALTER … DROP` y sentencias desconocidas | Alta | **Parcial.** `DialogoConfirmacionDML` existe y se dispara desde `PanelEditorSQLController` y `App`, pero se omite si `tipo` es `DESCONOCIDO` y no cubre `TRUNCATE`, `REPLACE` ni `ALTER … DROP` (V1 a V3). La detección de `WHERE` está duplicada y falla con comentarios y literales (V4) | 1 |
| M5 | I1, I3 | Crear `conexiones.json`, su directorio, exportaciones y logs con permisos restrictivos (`600` / `700`) | Media | **No implementado.** Permisos medidos: archivo `rw-r--r--`, directorio `rwxr-xr-x`; no hay referencias a permisos POSIX en `src/main` (H2). Windows no medido | 2 |
| M6 | D1, E3, I5 | Límites de tamaño de archivo, filas, columnas y longitud de registro; `StreamReadConstraints`; si se lee `.xlsx`: `ZipSecureFile` y POI actual | Media | **No implementado.** Sin límites en los importadores y `readTree` carga todo en memoria (S2, S3). XXE y zip-bomb no aplican hoy: no se lee `.xlsx`. `readTree` no deserializa a clases | 2 |
| M7 | T3 | Importar dentro de una transacción y validar el contenido antes de insertar | Baja | **Parcial.** `ImportadorJSON` valida la estructura antes de abrir la conexión; ambos insertan fila por fila sin transacción y `asText()` descarta valores anidados (S6) | 3 |
| M8 | S2 | TLS por defecto y advertencia cuando la conexión no es cifrada | Media | **Parcial.** `Conexion` tiene la opción SSL y `ConexionDAOMySQL` aplica `PARAMS_CON_SSL` o `PARAMS_SIN_SSL` según ella; con SSL desactivado la URL lleva `allowPublicKeyRetrieval=true` (O1). Valor por defecto y advertencia: no verificados; PostgreSQL no revisado | 3 |
| M9 | I2 | No propagar texto del driver sin filtrar; no registrar contraseñas, URL ni SQL con datos; logging unificado | Media | **Parcial.** Controles activos: `toString()` sin contraseña, URL sin credenciales, `PasswordField`, textos fijos en el diálogo de prueba. Pendiente: los DAO concatenan `e.getMessage()` (H4), Jackson repite valores en la causa (H5), `ConnectionProvider` usa JUL con URL y mensajes del driver (H6, H7) y registra SQL completo (V10) | 2 |
| M10 | R1, R2 | Bitácora local de sentencias, importaciones y exportaciones, sin datos sensibles | Baja | **Parcial.** `HistorialQuerys` conserva las últimas 50 consultas (`LIMITE = 50`) pero no es una bitácora de auditoría; solo se registra la ruta de las exportaciones. Si el historial se persiste: no verificado | 4 |
| M11 | D2 | Límite de filas por defecto (`setMaxRows`) y timeout de consultas | Media | **No implementado.** Búsqueda en `src/main`: sin `setMaxRows`, `setQueryTimeout` ni `setFetchSize` | 3 |
| M12 | D3 | Escritura atómica (temporal más `ATOMIC_MOVE`), copia de respaldo y manejo de archivo corrupto | Media | **No implementado.** `persistir` trunca el archivo en sitio (H3) y sin bloqueo entre instancias; sin copia de respaldo. Efecto sobre el arranque: no verificado | 2 |
| M13 | I4, D4 | Neutralizar celdas de texto que empiezan con `=`, `+`, `-`, `@`, tabulador o `\r` (sin alterar números); validar límites de Excel | Alta | **No implementado.** `ExportadorCSV.escaparCelda` no revisa el primer carácter (S1). `ExportadorExcel` escribe texto como celdas de texto (estimado) pero no valida límites de columnas ni de celda (S5). Advertencia previa a exportar: no revisada | 1 |
| M14 | E2 | Documentar cuentas de mínimo privilegio y mostrar el usuario conectado | Baja | **No verificado.** No se revisó la UI ni la documentación (`SECURITY.md`) | 4 |
| M15 | E4 | Análisis periódico de dependencias y actualización de POI antes de leer `.xlsx` | Baja | **Parcial.** Sin evidencia de análisis automático en lo revisado; revisión manual: `poi-ooxml` 5.2.5 < 5.4.0 (S4), no explotable porque solo se escribe | 4 |
| M16 | T5 | Validar `host` y `basedatos` antes de armar la URL JDBC | Baja | **No implementado.** `construirUrl` usa `String.format` sin validar; solo `getTablas` valida el nombre de la base (O1) | 3 |

## 7. Supuestos y riesgos residuales

- El equipo de la persona usuaria no está comprometido y el sistema operativo aísla los perfiles.
- El servidor de base de datos aplica sus propios controles de acceso.
- `SqlValidator` y su diálogo reducen accidentes, pero no sustituyen los permisos de la cuenta de base de datos (M14).
- Las contraseñas existen como `String` inmutable en memoria durante la vida de la aplicación (H8); no se puede borrar, solo reducir la retención.
- Riesgo residual de M1: cifrar sin una clave que no esté junto al archivo solo ofusca; la decisión de dónde obtener la clave está pendiente.

## 8. Limitaciones y verificación pendiente

- Este modelo no ejecutó código nuevo: usa los resultados de las tres revisiones (Linux, sin servidor de base de datos real para la mayoría de casos) y búsquedas sobre `src/main` en el commit `7b39aa5`.
- Sin medir: permisos y ACL en Windows, modo portable, PostgreSQL y SQLite frente a varias sentencias, credenciales incorrectas contra un servidor real.
- No verificado: valor por defecto de SSL y advertencia al usuario (M8), persistencia del historial (M10), documentación de privilegios (M14), advertencia previa a exportar (M13), efecto de un `conexiones.json` corrupto sobre el arranque (M12).

## 9. Próximos pasos

- Abrir issues individuales para las mitigaciones de prioridad 1: M1, M3, M4 y M13.
- Seguir con las de prioridad 2: M2, M5, M6, M9 y M12, y con las remediaciones R1 a R8 de #1591.
- Actualizar este documento cuando cambie el estado de un control, o al añadir nuevos importadores, generadores o formatos de exportación.
