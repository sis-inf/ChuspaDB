# Revisión de seguridad: importadores y exportadores (CSV, JSON y Excel)

Revisión del issue #1593. Base revisada: rama `dev` de sis-inf/ChuspaDB, commit `cd3c69a`.

## 1. Alcance y método

Se revisaron las cinco clases de `src/main/java/edu/sisinf/estante/servicio/` (paquete `edu.sisinf.chuspadb.servicio`):

| Clase | Líneas | Función |
| --- | --- | --- |
| `ImportadorCSV.java` | 350 | Lee un CSV con un analizador propio e inserta cada registro con `PreparedStatement` |
| `ImportadorJSON.java` | 207 | Lee un array de objetos JSON con Jackson e inserta cada objeto |
| `ExportadorCSV.java` | 163 | Escribe un `ResultadoQuery` como CSV UTF-8 |
| `ExportadorJSON.java` | 201 | Escribe un `ResultadoQuery` como array JSON con serialización manual |
| `ExportadorExcel.java` | 147 | Escribe un `ResultadoQuery` como `.xlsx` con Apache POI (`XSSFWorkbook`) |

Dependencias relevantes del `pom.xml`: `poi-ooxml` 5.2.5 y `jackson-databind` 2.22.2. No hay librería de CSV: `ImportadorCSV` implementa su propio analizador.

Método: lectura estática del código y búsquedas con `grep`. No se ejecutó la aplicación ni se probaron archivos maliciosos. Cada hallazgo indica su tipo de evidencia:

- **Leído**: se comprobó en el código fuente, con archivo y método o línea.
- **Estimado**: se deduce del código o del comportamiento documentado de una librería, pero no se ejecutó.
- **No verificado**: depende de una prueba que no se hizo (ver sección 8).

## 2. Contexto de uso

- `ImportadorCSV` e `ImportadorJSON` **no se llaman desde ningún controlador ni desde `App.java`** en esta versión (Leído, búsqueda de las clases en `src/main/java`). Sus riesgos son latentes: aplican en cuanto se conecten a la interfaz.
- Los exportadores sí están en uso: `PanelResultadoQueryController` usa `ExportadorJSON` y `ExportadorExcel`, y `App.java` crea un `ExportadorCSV` (Leído). El archivo destino lo elige el usuario con un `FileChooser` (`showSaveDialog`).
- Los exportadores reciben un `ResultadoQuery` que ya está completo en memoria (`getFilas()` devuelve `List<List<Object>>`). Por eso el consumo de memoria al exportar depende del tamaño del resultado de la consulta, no solo del exportador.
- Flujo de datos relevante: un archivo no confiable podría entrar por un importador a la base de datos y salir después por un exportador hacia otro programa (por ejemplo, Excel). Los hallazgos de la sección 4.2 dependen de esa cadena.

## 3. Resumen

| Tema | Resultado |
| --- | --- |
| `PreparedStatement` en inserts | Correcto en ambos importadores (sección 4.1) |
| Validación de identificadores SQL | Correcta, con coincidencia completa de expresión regular (sección 4.1) |
| CSV formula injection | **Sin mitigación** en `ExportadorCSV` (S1) |
| Límites de memoria y tamaño | **Sin límites** de archivo, filas, columnas ni longitud de registro en los importadores (S2, S3); `ExportadorExcel` usa `XSSFWorkbook` en memoria (S5) |
| XXE y zip-bomb en POI | No aplican hoy: el código solo escribe `.xlsx` (sección 4.4); versión 5.2.5 por debajo de 5.4.x (S4) |
| Serialización JSON | Escape manual correcto de caracteres de control; observaciones menores (sección 4.5) |

## 4. Evaluación por tema

### 4.1 `PreparedStatement` e identificadores SQL

- Ambos importadores arman el `INSERT` con `StringBuilder` y marcadores `?`, y asignan cada valor con `stmt.setString(...)` (`ImportadorCSV.java` línea 154 y siguientes; `ImportadorJSON.java` líneas 101 a 107). Ningún valor del archivo se concatena en la sentencia (Leído).
- Los nombres de tabla y de columnas sí se concatenan, pero antes pasan por `validarIdentificador`, que exige `IDENTIFICADOR_SEGURO.matcher(identificador).matches()` con el patrón `[A-Za-z_][A-Za-z0-9_]*` (`ImportadorCSV.java` línea 316, `ImportadorJSON.java` línea 204). Como se usa `matches()`, la coincidencia es completa y no admite espacios, comillas, puntos ni punto y coma (Leído).
- Limitaciones, sin impacto de inyección: no se entrecomillan los identificadores, por lo que una columna que sea palabra reservada fallará en la base de datos; tampoco se admite el formato `esquema.tabla`.

### 4.2 CSV formula injection

- `ExportadorCSV.escaparCelda` solo entrecomilla cuando el texto contiene coma, comilla doble, `\n` o `\r`. No revisa el primer carácter, así que una celda que empiece con `=`, `+`, `-` o `@` se escribe sin cambios (Leído).
- Consecuencia: si la base contiene un valor como `=HYPERLINK(...)` y se exporta, al abrir el CSV en una hoja de cálculo ese texto puede interpretarse como fórmula (Estimado: no se abrió un archivo generado en Excel). El valor puede llegar a la base por cualquier vía de escritura, incluidos los importadores.
- `ImportadorCSV` no evalúa fórmulas: guarda el texto tal cual (Leído). El riesgo se materializa al exportar o al abrir el resultado en otra herramienta.
- `ExportadorExcel.escribirValor` usa `setCellValue(String)` para los textos, que crea una celda de tipo texto y no una fórmula (Estimado: comportamiento documentado de POI, no verificado abriendo el `.xlsx`). El riesgo en Excel es por tanto menor que en CSV.
- `ExportadorJSON` no tiene este problema en el formato, pero cualquier herramienta que convierta ese JSON a CSV o Excel lo reintroduce.

Mitigación propuesta para `ExportadorCSV` (no se implementa en este PR):

```java
private static String neutralizarFormula(String texto) {
    if (!texto.isEmpty()) {
        char c = texto.charAt(0);
        if (c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r') {
            return "'" + texto;
        }
    }
    return texto;
}
```

Aplicarla solo a valores que sean `String`, no a instancias de `Number`, para no alterar números negativos. Además, entrecomillar la celda cuando se prefije. Decisión pendiente para el equipo: un texto numérico como `"-5"` quedaría con el prefijo.

### 4.3 Límites de memoria y tamaño

`ImportadorCSV`:

- `leerRegistro` sigue leyendo líneas mientras haya una comilla abierta y acumula todo en un `StringBuilder`. Un archivo con una comilla `"` sin cerrar al inicio hace que **el resto del archivo quede en un solo registro** (Leído). `alternarComillas` alterna con cualquier `"`, incluso en medio de un campo sin comillas, como en `5" tubo` (Leído).
- `BufferedReader.readLine()` no limita la longitud de una línea (comportamiento de Java). Un archivo grande sin saltos de línea se carga entero en memoria (Estimado).
- No hay límite de tamaño de archivo, de número de registros ni de número de columnas (Leído, no existe ninguna comprobación en el código).
- La lista `errores` crece sin límite si muchas filas fallan (Leído).

`ImportadorJSON`:

- `mapper.readTree(reader)` (línea 78) construye el árbol completo del documento en memoria. No hay límite de tamaño del archivo ni de filas (Leído).
- El `ObjectMapper` solo habilita `FAIL_ON_TRAILING_TOKENS` (línea 40). No se configura `StreamReadConstraints`. Jackson aplica límites por defecto (por ejemplo, profundidad de anidamiento y longitud de cadenas), pero no limita el tamaño total del documento; los valores exactos para la versión 2.22.2 no se verificaron (Estimado).
- La lista `errores` también crece sin límite (Leído).

`ExportadorExcel`:

- Usa `XSSFWorkbook`, que mantiene todo el libro en memoria (línea 54), y ejecuta `autoSizeColumn` para cada columna sobre todas las filas (Leído). El único límite es el de filas de Excel, 1.048.576 (líneas 26 y 114) (Leído).
- `SXSSFWorkbook` escribe por ventana y reduce la memoria, pero obliga a registrar las columnas para el autoajuste (Estimado: comportamiento documentado de POI).

`ExportadorCSV` y `ExportadorJSON` escriben fila por fila con `BufferedWriter` (Leído). Su consumo adicional es bajo; el límite real lo marca el `ResultadoQuery` ya cargado.

### 4.4 Apache POI: XXE y zip-bomb

- `ExportadorExcel` solo **escribe** archivos. La búsqueda de `WorkbookFactory`, `OPCPackage`, `new XSSFWorkbook(` con argumentos y `ZipSecureFile` en `src/main/java` solo encuentra `new XSSFWorkbook()` sin argumentos en `ExportadorExcel.java` línea 54 (Leído). No hay lectura de `.xlsx`, así que XXE, entidades XML expandidas y zip-bomb **no son explotables hoy**.
- Versión: el `pom.xml` fija `poi-ooxml` 5.2.5. Los avisos de seguridad de Apache POI (https://security.apache.org/projects/poi/) indican que las versiones de `poi-ooxml` anteriores a 5.4.0 procesan archivos ZIP con entradas de nombre duplicado sin rechazarlos (CVE-2025-31672). Afecta al procesar archivos, no al escribirlos, por lo que no es explotable en el uso actual (S4).
- Si se añade un importador de Excel, antes de leer archivos no confiables hay que: subir a una versión actual de la serie 5.4.x o posterior; configurar `ZipSecureFile` (`setMinInflateRatio`, `setMaxEntrySize`, `setMaxTextSize`); limitar el tamaño del archivo antes de abrirlo; y preferir las APIs de lectura por eventos para archivos grandes.

### 4.5 JSON (Jackson y serialización manual)

- `ExportadorJSON.escaparCadena` escapa `"`, `\`, `\n`, `\r`, `\t` y cualquier carácter menor que `0x20` como `\u00XX` (Leído). Los valores `NaN` e infinito de `Double` y `Float` se escriben como `null`, y se mantiene JSON válido (Leído).
- Los nombres de columna se escapan igual. Si una consulta devuelve dos columnas con el mismo nombre (por ejemplo `a.id` y `b.id`), el objeto resultante tiene claves duplicadas: es JSON sintácticamente válido, pero ambiguo al reimportarlo (Estimado, S8).
- `ImportadorJSON` convierte los valores con `valor.asText()`. Para objetos o arrays anidados devuelve una cadena vacía sin avisar, y se pierde información sin error (Leído, S6).
- Las columnas se toman solo del **primer** objeto del array. Las claves extra de los demás objetos se ignoran sin aviso, y las que faltan se insertan como `NULL` (Leído).

### 4.6 Integridad, errores y registros

- Ambos importadores insertan fila por fila, sin transacción: un fallo a mitad deja una importación parcial (Leído, S6).
- `ImportadorCSV` abre la conexión JDBC **antes** de leer y validar el archivo (try-with-resources con `dao.abrir`); `ImportadorJSON` valida la estructura completa antes de abrirla (Leído).
- `ImportadorCSV` registra `e.getMessage()` de las excepciones SQL con nivel `WARNING` y los agrega a la lista de errores devuelta al usuario. Los mensajes del controlador JDBC pueden incluir el valor rechazado o detalles del esquema (Estimado, S7). `ImportadorJSON` registra solo el `SQLState` con nivel `debug` (Leído).
- Los tres exportadores abren el archivo destino directamente, sin archivo temporal, y sobrescriben el contenido. Si la escritura falla a mitad, queda un archivo parcial (Leído, S9). `ExportadorCSV` y `ExportadorExcel` validan antes de abrir el archivo para reducir este caso.
- `ExportadorExcel` solo captura `IOException`. POI lanza `IllegalArgumentException` si una celda supera los 32.767 caracteres o si el índice de columna pasa de 16.383 (Estimado: comportamiento documentado de POI, no probado). El código valida el máximo de filas pero no estos dos límites (S5).

## 5. Hallazgos priorizados

| ID | Prioridad | Clase | Hallazgo | Tipo de evidencia | Mejora propuesta |
| --- | --- | --- | --- | --- | --- |
| S1 | Alta | `ExportadorCSV` | No se neutralizan celdas que empiezan con `=`, `+`, `-`, `@`, tabulador o `\r` | Leído (comportamiento en Excel: Estimado) | Prefijar con `'` los textos peligrosos (solo `String`) y entrecomillar; ver 4.2 |
| S2 | Media | `ImportadorCSV` | Una comilla sin cerrar acumula todo el archivo en un registro; `readLine()` sin límite de longitud | Leído | Límite de longitud de registro y de líneas por registro; error claro al superarlo |
| S3 | Media | `ImportadorCSV`, `ImportadorJSON` | Sin límite de tamaño de archivo, filas o columnas; `readTree` carga todo el documento | Leído (límites de Jackson 2.22.2: Estimado) | Validar `Files.size` antes de abrir; configurar `StreamReadConstraints`; leer JSON por flujo con `JsonParser` |
| S4 | Baja | `ExportadorExcel` (dependencia) | `poi-ooxml` 5.2.5 está por debajo de 5.4.0, versión que corrige el procesamiento de ZIP con entradas duplicadas; hoy no es explotable porque solo se escribe | Leído | Subir a una versión actual de 5.4.x o posterior antes de añadir cualquier lectura de `.xlsx` |
| S5 | Media | `ExportadorExcel` | `XSSFWorkbook` en memoria con `autoSizeColumn` sobre todas las filas; no se validan 16.384 columnas ni 32.767 caracteres por celda y las excepciones de POI no se encapsulan | Leído (límites de POI: Estimado) | Usar `SXSSFWorkbook` para resultados grandes; validar columnas y longitud de texto; capturar `IllegalArgumentException` como `ErrorPersistencia` |
| S6 | Baja | `ImportadorCSV`, `ImportadorJSON` | Inserción fila por fila sin transacción; `asText()` descarta objetos y arrays anidados; columnas solo del primer objeto | Leído | Transacción con confirmación al final o reversión, y rechazar valores anidados |
| S7 | Baja | `ImportadorCSV` | Se registra y devuelve `e.getMessage()` del controlador JDBC, que puede contener valores o datos del esquema | Leído (contenido del mensaje: Estimado) | Registrar solo `SQLState` como hace `ImportadorJSON` y devolver un mensaje genérico con el número de fila |
| S8 | Baja | `ExportadorJSON` | Columnas con el mismo nombre producen claves duplicadas | Estimado | Detectar duplicados y renombrar o rechazar |
| S9 | Baja | Exportadores | Escritura directa sobre el destino: un fallo deja un archivo parcial | Leído | Escribir en un temporal del mismo directorio y mover al terminar |

Sin hallazgo, por estar bien resueltos: uso de `PreparedStatement` para los valores y validación de identificadores (sección 4.1); escape de caracteres de control en `ExportadorJSON` (sección 4.5).

## 6. Checklist de seguridad para cambios futuros

Antes de aprobar un cambio en `ImportadorCSV`, `ImportadorJSON`, `ExportadorCSV`, `ExportadorJSON`, `ExportadorExcel` o un servicio nuevo de importación o exportación:

- [ ] Los valores del archivo llegan a la base solo con `PreparedStatement` y `setXxx`; ningún valor se concatena en el SQL.
- [ ] Los nombres de tabla y columna se validan con coincidencia completa (`matches()`) antes de concatenarlos.
- [ ] El tamaño del archivo se comprueba antes de abrirlo, y hay límites de filas, columnas y longitud de registro.
- [ ] Una comilla sin cerrar o una línea muy larga no hace crecer la memoria sin límite.
- [ ] Jackson tiene `StreamReadConstraints` configurado y los documentos grandes se leen por flujo.
- [ ] La importación se hace dentro de una transacción o documenta que puede quedar parcial.
- [ ] Las exportaciones a CSV neutralizan las celdas de texto que empiezan con `=`, `+`, `-`, `@`, tabulador o `\r`, sin alterar los números.
- [ ] Los límites de Excel (1.048.576 filas, 16.384 columnas, 32.767 caracteres por celda) se validan, y las excepciones de POI se convierten en `ErrorPersistencia`.
- [ ] Si se lee un `.xlsx`: se usa una versión actual de POI, `ZipSecureFile` está configurado, hay límite de tamaño y se prueba con un archivo malicioso.
- [ ] Los mensajes de error y los registros no incluyen valores del archivo, contraseñas ni mensajes completos del controlador JDBC.
- [ ] Las exportaciones escriben primero en un archivo temporal y lo mueven al terminar.
- [ ] Hay pruebas para: formula injection, comilla sin cerrar, archivo vacío, archivo grande, caracteres de control y columnas duplicadas.
- [ ] Las dependencias (`poi-ooxml`, `jackson-databind` y sus transitivas) se revisan contra avisos de seguridad antes de subir de versión.

## 7. Seguimiento sugerido

Este documento no modifica código. Las mejoras de las secciones 4 y 5 deberían abrirse como issues propios, empezando por S1 (CSV formula injection), S2 y S3 antes de conectar los importadores a la interfaz.

## 8. Limitaciones y verificación pendiente

- Auditoría estática: no se ejecutó la aplicación ni se probaron archivos maliciosos.
- No se abrió un CSV ni un `.xlsx` generados en Excel o LibreOffice para confirmar el comportamiento de S1.
- Los límites por defecto de Jackson 2.22.2 y de POI 5.2.5 no se contrastaron con la documentación de esas versiones; los valores citados como "Estimado" deben confirmarse.
- Pendiente de prueba manual: importar un CSV con una comilla sin cerrar (S2), un JSON de gran tamaño (S3) y exportar 1.048.575 filas a Excel (S5).
- No se evaluaron los controladores que invocan los exportadores ni el módulo de conexión a la base de datos.
