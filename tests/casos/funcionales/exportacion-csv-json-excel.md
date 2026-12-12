# Plan de pruebas manuales: exportación a CSV, JSON y Excel

## 1. Objetivo y alcance

**Objetivo:** comprobar que los resultados de una consulta se exportan a CSV, JSON y `.xlsx` sin perder ni alterar datos, y que los casos borde (comas, comillas, saltos de línea, `NULL`, UTF-8, resultado vacío) y los fallos (cancelación, ruta sin permisos) se manejan sin cerrar la aplicación.

**Cubierto (comportamiento vigente en `dev`):**

- Panel de resultados (`PanelResultadoQuery.fxml`, `PanelResultadoQueryController`): botón **Exportar CSV...**, que abre un menú contextual con **Exportar a CSV...**, **Exportar a JSON...** y **Exportar a Excel...**; habilitado/deshabilitado del botón según el tipo de resultado.
- CSV: `App.exportarCSV` → `ExportadorCSV`. Se ejecuta en el hilo de la interfaz. Filtro del `FileChooser`: `CSV (*.csv)`.
- JSON: `PanelResultadoQueryController.exportarJSON` → `ExportadorJSON`. Se ejecuta en segundo plano y muestra `Exportando resultado a JSON...` en la etiqueta de estado. Filtro: `JSON (*.json)`.
- Excel: `PanelResultadoQueryController.exportarExcel` → `ExportadorExcel`. En segundo plano, muestra `Exportando resultado a Excel...`. Filtro: `Excel (*.xlsx)`.

Formato que produce cada exportador (leído del código de `dev`, es lo que se verifica):

| Aspecto | CSV | JSON | Excel |
| --- | --- | --- | --- |
| Codificación | UTF-8 **sin BOM** | UTF-8 sin BOM | `.xlsx` (Office Open XML) |
| Estructura | 1.ª línea = nombres de columna; separador `,`; fin de línea `\n` (LF), también tras la última fila | Array de objetos, uno por fila; sangría de 2 y 4 espacios; termina en `]\n` | Hoja única `Resultado`; fila 1 = encabezados; datos desde la fila 2; columnas autoajustadas |
| `NULL` | Celda vacía (`a,,c`) | `null` | Celda en blanco |
| Números | `toString()` de Java (`1500.5`) | Sin comillas (`1500.5`); `NaN`/`Infinity` → `null` | Celda numérica |
| Texto con `,` `"` `\n` `\r` | Entre comillas dobles; `"` interno duplicado (`""`) | Escapado (`\"`, `\n`, `\t`, `\\`) | Texto literal |
| Resultado vacío | Solo la línea de encabezados | `[` + `\n` + `]` + `\n` | Solo la fila de encabezados |
| Filas exportadas | **Todas** las del resultado, no solo la página visible | Todas | Todas |

**Fuera de alcance:**

- Importación de CSV/JSON (`ImportadorCSV`, `ImportadorJSON`).
- Rendimiento con resultados grandes (más de 10 000 filas) y el límite de 1 048 575 filas de `.xlsx`.
- Tipos propios de MySQL/PostgreSQL (`DATE`, `DECIMAL`, `BYTEA`, `JSONB`): se cubren en una suite específica de esos motores.
- Exportación desde el historial o desde el panel de información de tabla (no existe en `dev`).

## 2. Entorno y precondiciones

- **JDK y Maven:** el issue pide JDK 17+ y Maven 3.8+. **Verificado en `dev` (`3ebcf8a`):** `pom.xml` usa JavaFX 27.0.1, cuyos JAR están compilados para Java 25 (versión de clase 69); con JDK 17 `mvn javafx:run` falla con `module not found: javafx.controls`. Usar **JDK 25 o superior** y registrar en el informe la versión exacta (`java -version`, `mvn -version`).
- Código en la rama `dev` actualizada; arranque con `mvn javafx:run` desde la raíz del repositorio.
- Cliente `sqlite3` (para preparar la base de prueba) y, para verificar archivos, `xxd`/`od`, `python3` y `unzip` (en Windows, Git Bash los incluye salvo `python3`).
- No se requiere servidor externo: todos los casos usan SQLite.
- Programa para abrir `.xlsx`: Microsoft Excel o LibreOffice Calc.
- Carpeta de trabajo: `~/chuspadb-pruebas/export/`.

Preparación:

```bash
mkdir -p ~/chuspadb-pruebas/export/salida
# Guardar el script de la sección 3 como ~/chuspadb-pruebas/export/exportacion.sql y luego:
sqlite3 ~/chuspadb-pruebas/export/exportacion.db < ~/chuspadb-pruebas/export/exportacion.sql
sqlite3 ~/chuspadb-pruebas/export/exportacion.db "SELECT COUNT(*) FROM clientes; SELECT COUNT(*) FROM numeros;"
# Esperado: 5 y 120
```

Conexión en ChuspaDB (una sola vez, antes de DB-EXP-01):

1. **Archivo → Nueva conexión**. Nombre `Export QA`; Motor `SQLITE`; Base de datos `<HOME>/chuspadb-pruebas/export/exportacion.db`. **Guardar**.
2. Doble clic sobre `Export QA` en el árbol de conexiones. La barra de estado muestra `Export QA`.

Forma de ejecutar una consulta en todos los casos: escribirla en el editor SQL y pulsar **Ejecutar (Ctrl+Enter)**.

Forma de abrir el menú de exportación: pulsar **Exportar CSV...** en el panel de resultados. El menú contextual aparece en la esquina superior izquierda de la ventana (comportamiento actual; si aparece en otro lugar, anotarlo como observación, no como fallo).

## 3. Insumos embebidos

Script `exportacion.sql`:

```sql
CREATE TABLE clientes (
    id      INTEGER PRIMARY KEY,
    nombre  TEXT NOT NULL,
    ciudad  TEXT,
    saldo   REAL,
    nota    TEXT
);

INSERT INTO clientes VALUES (1, 'Ana Pérez', 'La Paz', 1500.5, 'Cliente frecuente');
INSERT INTO clientes VALUES (2, 'Pérez, Juan', 'Cochabamba', 0, 'Dijo "hola" y se fue');
INSERT INTO clientes VALUES (3, 'Multilínea', 'Sucre', 10,
                             'primera línea' || char(10) || 'segunda línea');
INSERT INTO clientes VALUES (4, 'Ñandú Ñuñoa', NULL, NULL, NULL);
INSERT INTO clientes VALUES (5, 'Ünïcödé ☕ 日本', 'Santa Cruz', -12.75,
                             'tab' || char(9) || 'separado');

CREATE TABLE numeros (n INTEGER PRIMARY KEY);
WITH RECURSIVE s(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM s WHERE x < 120)
INSERT INTO numeros SELECT x FROM s;
```

Consultas usadas por los casos:

| Alias | SQL |
| --- | --- |
| Q-TODO | `SELECT id, nombre, ciudad, saldo, nota FROM clientes ORDER BY id;` |
| Q-SIMPLE | `SELECT id, nombre FROM clientes WHERE id IN (1, 5) ORDER BY id;` |
| Q-VACIA | `SELECT id, nombre FROM clientes WHERE id < 0;` |
| Q-NUMEROS | `SELECT n FROM numeros ORDER BY n;` |
| Q-UPDATE | `UPDATE clientes SET saldo = saldo WHERE id = 1;` |

Comandos de verificación (ejecutar en la carpeta `salida/`):

```bash
# Ver bytes y finales de línea de un archivo de texto
xxd archivo.csv | head
# Validar JSON y mostrar su contenido
python3 -c "import json,sys; d=json.load(open(sys.argv[1],encoding='utf-8')); print(len(d)); print(d)" archivo.json
# Ver celdas de un .xlsx sin abrir Excel
unzip -l archivo.xlsx
unzip -p archivo.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'
unzip -p archivo.xlsx xl/sharedStrings.xml
```

## 4. Casos de prueba

### DB-EXP-01 — Exportar a CSV un resultado válido
- **Tipo:** Válido
- **Escenario:** exportación CSV básica con texto y números.
- **Datos de entrada:** consulta Q-SIMPLE; archivo `salida/simple.csv`.
- **Pasos:**
  1. Ejecutar Q-SIMPLE.
  2. Verificar que la etiqueta de estado muestra `2 filas (N ms)`.
  3. Abrir el menú de exportación y elegir **Exportar a CSV...**.
  4. En el `FileChooser`, verificar que el filtro es `CSV (*.csv)`, escribir `simple.csv` en `salida/` y guardar.
  5. Ejecutar `cat salida/simple.csv` y `xxd salida/simple.csv | head -3`.
- **Resultado esperado:** no aparece ningún diálogo de error; el archivo contiene exactamente estas 3 líneas, cada una terminada en `0a` (LF) y sin BOM (el archivo empieza con `69 64` = `id`):

  ```text
  id,nombre
  1,Ana Pérez
  5,Ünïcödé ☕ 日本
  ```

### DB-EXP-02 — Exportar a JSON un resultado válido
- **Tipo:** Válido
- **Escenario:** exportación JSON con tipos numéricos y texto.
- **Datos de entrada:** consulta Q-SIMPLE; archivo `salida/simple.json`.
- **Pasos:**
  1. Ejecutar Q-SIMPLE.
  2. Abrir el menú de exportación y elegir **Exportar a JSON...**.
  3. Verificar que el filtro es `JSON (*.json)`, guardar como `simple.json` en `salida/`.
  4. Observar la etiqueta de estado durante y después de la exportación.
  5. Ejecutar `cat salida/simple.json` y el comando `python3` de validación de la sección 3.
- **Resultado esperado:** la etiqueta muestra `Exportando resultado a JSON...` (puede ser muy breve) y vuelve a `2 filas (N ms)`; el botón de exportar queda habilitado; `python3` imprime `2` y `[{'id': 1, 'nombre': 'Ana Pérez'}, {'id': 5, 'nombre': 'Ünïcödé ☕ 日本'}]`; `id` aparece sin comillas en el archivo (`"id": 1`).

### DB-EXP-03 — Exportar a Excel (.xlsx) un resultado válido
- **Tipo:** Válido
- **Escenario:** exportación `.xlsx` con encabezados y tipos.
- **Datos de entrada:** consulta Q-TODO; archivo `salida/todo.xlsx`.
- **Pasos:**
  1. Ejecutar Q-TODO.
  2. Abrir el menú de exportación y elegir **Exportar a Excel...**.
  3. Verificar que el filtro es `Excel (*.xlsx)`, guardar como `todo.xlsx` en `salida/`.
  4. Ejecutar `unzip -p salida/todo.xlsx xl/workbook.xml | grep -o '<sheet [^>]*>'`.
  5. Abrir `todo.xlsx` en Excel o LibreOffice Calc.
- **Resultado esperado:** sin diálogo de error; existe una única hoja `name="Resultado"`; la fila 1 tiene `id | nombre | ciudad | saldo | nota`; hay 5 filas de datos (filas 2 a 6); `id` y `saldo` son celdas numéricas (alineadas a la derecha; `1500.5`, `0`, `10`, `-12.75`); la fila de `Ñandú Ñuñoa` tiene `ciudad`, `saldo` y `nota` en blanco.

### DB-EXP-04 — CSV con comas y comillas dobles
- **Tipo:** Borde
- **Escenario:** escape de separadores y comillas según RFC 4180.
- **Datos de entrada:** `SELECT id, nombre, nota FROM clientes WHERE id = 2;`; archivo `salida/comillas.csv`.
- **Pasos:**
  1. Ejecutar la consulta.
  2. Exportar a CSV como `comillas.csv`.
  3. Ejecutar `cat salida/comillas.csv`.
  4. Ejecutar `python3 -c "import csv; print(list(csv.reader(open('salida/comillas.csv', encoding='utf-8'))))"`.
- **Resultado esperado:** la segunda línea es exactamente `2,"Pérez, Juan","Dijo ""hola"" y se fue"`; `python3` imprime `[['id', 'nombre', 'nota'], ['2', 'Pérez, Juan', 'Dijo "hola" y se fue']]` (3 columnas, no 4).

### DB-EXP-05 — CSV con saltos de línea y tabulaciones dentro de una celda
- **Tipo:** Borde
- **Escenario:** una celda con `\n` no debe partir la fila.
- **Datos de entrada:** `SELECT id, nota FROM clientes WHERE id IN (3, 5) ORDER BY id;`; archivo `salida/saltos.csv`.
- **Pasos:**
  1. Ejecutar la consulta.
  2. Exportar a CSV como `saltos.csv`.
  3. Ejecutar `cat -A salida/saltos.csv` (en Windows/Git Bash también funciona).
  4. Ejecutar `python3 -c "import csv; r=list(csv.reader(open('salida/saltos.csv', encoding='utf-8'))); print(len(r)); print(r)"`.
- **Resultado esperado:** la celda de `id=3` está entre comillas y contiene un salto real: `3,"primera línea$` / `segunda línea"$`; la celda con tabulación (`id=5`) **no** va entre comillas (`5,tab^Iseparado$`), porque el código solo entrecomilla `,` `"` `\n` `\r`; `python3` imprime `3` filas (encabezado + 2) y la nota de `id=3` es `'primera línea\nsegunda línea'`.

### DB-EXP-06 — Valores NULL en los tres formatos
- **Tipo:** Borde
- **Escenario:** representación de `NULL` en cada formato.
- **Datos de entrada:** `SELECT id, ciudad, saldo, nota FROM clientes WHERE id = 4;`; archivos `salida/nulos.csv`, `salida/nulos.json`, `salida/nulos.xlsx`.
- **Pasos:**
  1. Ejecutar la consulta y verificar en la tabla que `ciudad`, `saldo` y `nota` se ven vacías.
  2. Exportar a CSV como `nulos.csv`; a JSON como `nulos.json`; a Excel como `nulos.xlsx`.
  3. Ejecutar `cat salida/nulos.csv` y `cat salida/nulos.json`.
  4. Abrir `nulos.xlsx` y seleccionar la celda `B2`.
- **Resultado esperado:** CSV: segunda línea `4,,,` (sin texto `null` ni `NULL`); JSON: `"ciudad": null`, `"saldo": null`, `"nota": null` sin comillas en `null`; Excel: `B2`, `C2` y `D2` están vacías (la barra de fórmulas no muestra nada, ni siquiera un espacio).

### DB-EXP-07 — Tildes, eñes, emoji y caracteres CJK (UTF-8)
- **Tipo:** Borde
- **Escenario:** los caracteres no ASCII se conservan byte a byte.
- **Datos de entrada:** `SELECT nombre FROM clientes WHERE id IN (4, 5) ORDER BY id;`; archivos `salida/utf8.csv`, `salida/utf8.json`, `salida/utf8.xlsx`.
- **Pasos:**
  1. Ejecutar la consulta.
  2. Exportar a los tres formatos.
  3. Ejecutar `xxd salida/utf8.csv`.
  4. Ejecutar `python3 -c "import json; print(json.load(open('salida/utf8.json', encoding='utf-8')))"`.
  5. Abrir `utf8.xlsx` en Excel o LibreOffice.
- **Resultado esperado:** en `xxd` la `Ñ` aparece como `c3 91`, la `ú` como `c3 ba`, `☕` como `e2 98 95` y `日` como `e6 97 a5`; `python3` imprime `[{'nombre': 'Ñandú Ñuñoa'}, {'nombre': 'Ünïcödé ☕ 日本'}]`; en `.xlsx` ambos nombres se ven idénticos a la tabla de ChuspaDB. **Observación esperada (no es fallo):** al abrir `utf8.csv` con doble clic en Excel de Windows los caracteres pueden verse mal porque el CSV no lleva BOM; registrar la captura como evidencia de usabilidad.

### DB-EXP-08 — Resultado vacío (0 filas)
- **Tipo:** Borde
- **Escenario:** exportar un `SELECT` válido que no devuelve filas.
- **Datos de entrada:** consulta Q-VACIA; archivos `salida/vacio.csv`, `salida/vacio.json`, `salida/vacio.xlsx`.
- **Pasos:**
  1. Ejecutar Q-VACIA y verificar que la etiqueta muestra `0 filas (N ms)` y que el botón de exportar está habilitado.
  2. Exportar a los tres formatos.
  3. Ejecutar `xxd salida/vacio.csv` y `xxd salida/vacio.json`.
  4. Abrir `vacio.xlsx`.
- **Resultado esperado:** ningún diálogo de error; CSV contiene solo `id,nombre\n` (10 bytes); JSON contiene exactamente `[\n]\n` (4 bytes: `5b 0a 5d 0a`) y `python3 -c "import json; print(json.load(open('salida/vacio.json')))"` imprime `[]`; `.xlsx` tiene la hoja `Resultado` solo con la fila de encabezados `id | nombre`.

### DB-EXP-09 — Se exportan todas las filas, no solo la página visible
- **Tipo:** Borde
- **Escenario:** la paginación del panel (50/100/500 filas por página) no recorta la exportación.
- **Datos de entrada:** consulta Q-NUMEROS (120 filas); **Filas por página** = `50`; archivos `salida/paginado.csv`, `salida/paginado.json`.
- **Pasos:**
  1. Ejecutar Q-NUMEROS.
  2. Verificar que la etiqueta de página muestra `Página 1 de 3` y que la tabla muestra `1` a `50`.
  3. Pulsar **Siguiente** hasta `Página 3 de 3`.
  4. Exportar a CSV y a JSON.
  5. Ejecutar `wc -l salida/paginado.csv`, `tail -1 salida/paginado.csv` y `python3 -c "import json; d=json.load(open('salida/paginado.json')); print(len(d), d[0], d[-1])"`.
- **Resultado esperado:** `wc -l` = `121` (encabezado + 120); la última línea es `120`; `python3` imprime `120 {'n': 1} {'n': 120}`.

### DB-EXP-10 — Cancelar el FileChooser
- **Tipo:** Inválido
- **Escenario:** el usuario abre el diálogo de guardado y lo cierra sin elegir archivo.
- **Datos de entrada:** consulta Q-SIMPLE; contenido previo de `salida/` anotado con `ls -la salida/`.
- **Pasos:**
  1. Ejecutar Q-SIMPLE.
  2. Elegir **Exportar a CSV...** y pulsar **Cancelar** en el `FileChooser`.
  3. Repetir con **Exportar a JSON...** y con **Exportar a Excel...**.
  4. Ejecutar `ls -la salida/` y comparar con lo anotado.
  5. Ejecutar de nuevo Q-SIMPLE.
- **Resultado esperado:** en ninguno de los tres intentos aparece un diálogo de error; la etiqueta de estado sigue mostrando `2 filas (N ms)` (no queda `Exportando...`); el botón de exportar sigue habilitado; `salida/` no tiene archivos nuevos; la aplicación sigue respondiendo (paso 5 funciona).

### DB-EXP-11 — Guardar en una ruta sin permisos de escritura
- **Tipo:** Inválido
- **Escenario:** la escritura falla por permisos del sistema operativo.
- **Datos de entrada:** consulta Q-SIMPLE; carpeta de solo lectura `salida/bloqueada/`:
  - Linux/macOS: `mkdir -p ~/chuspadb-pruebas/export/salida/bloqueada && chmod 555 ~/chuspadb-pruebas/export/salida/bloqueada`
  - Windows (PowerShell): `New-Item -ItemType Directory "$HOME\chuspadb-pruebas\export\salida\bloqueada"; icacls "$HOME\chuspadb-pruebas\export\salida\bloqueada" /deny "${env:USERNAME}:(W)"`
- **Pasos:**
  1. Ejecutar Q-SIMPLE.
  2. Exportar a CSV como `bloqueada/sin-permiso.csv`.
  3. Exportar a JSON como `bloqueada/sin-permiso.json`.
  4. Exportar a Excel como `bloqueada/sin-permiso.xlsx`.
  5. Ejecutar `ls -la salida/bloqueada/`.
  6. Restaurar permisos: `chmod 755 …/bloqueada` (Linux/macOS) o `icacls "…\bloqueada" /remove:d "${env:USERNAME}"` (Windows).
- **Resultado esperado:** en cada intento aparece una alerta de error y la aplicación no se cierra:
  - CSV: título `Error exportando`, cabecera `No se pudo exportar CSV`, mensaje `Error al exportar archivo CSV`.
  - JSON: título `Error exportando`, cabecera `No se pudo exportar JSON`, mensaje del sistema operativo (por ejemplo `…sin-permiso.json (Permission denied)` o `(Acceso denegado)`).
  - Excel: título `Error exportando`, cabecera `No se pudo exportar Excel`, mensaje del sistema operativo.
  - Tras cerrar cada alerta, la etiqueta de estado vuelve a `2 filas (N ms)` y el botón de exportar queda habilitado; `bloqueada/` sigue vacía.

### DB-EXP-12 — Exportar sin resultado de lectura (sentencia de escritura o error)
- **Tipo:** Inválido
- **Escenario:** solo se exportan resultados de `SELECT`.
- **Datos de entrada:** Q-UPDATE; luego `SELECT * FROM tabla_que_no_existe;`.
- **Pasos:**
  1. Ejecutar Q-UPDATE y confirmar si aparece el diálogo de confirmación DML.
  2. Verificar la etiqueta de estado y el estado del botón **Exportar CSV...**.
  3. Ejecutar `SELECT * FROM tabla_que_no_existe;`.
  4. Verificar la etiqueta de estado y el botón.
- **Resultado esperado:** tras Q-UPDATE la etiqueta muestra `1 filas afectadas (N ms)` y el botón está **deshabilitado** (no se puede abrir el menú); tras el `SELECT` erróneo la etiqueta muestra un mensaje de error que menciona `tabla_que_no_existe` y el botón sigue deshabilitado; no se crea ningún archivo.

### DB-EXP-13 — Sobrescribir un archivo existente
- **Tipo:** Válido
- **Escenario:** exportar sobre un archivo que ya existe reemplaza su contenido completo.
- **Datos de entrada:** `salida/simple.csv` creado en DB-EXP-01 (3 líneas); consulta Q-NUMEROS.
- **Pasos:**
  1. Ejecutar Q-NUMEROS.
  2. Exportar a CSV eligiendo `salida/simple.csv`.
  3. Aceptar la confirmación de reemplazo del sistema operativo.
  4. Ejecutar `head -2 salida/simple.csv` y `wc -l salida/simple.csv`.
- **Resultado esperado:** el diálogo del sistema pide confirmar el reemplazo; el archivo queda con `n` / `1` en las dos primeras líneas y `121` líneas en total (no quedan restos de `nombre` ni de `Ana Pérez`).

### DB-EXP-14 — Nombre de archivo sin extensión
- **Tipo:** Borde
- **Escenario:** el usuario escribe un nombre sin `.csv`, `.json` ni `.xlsx`.
- **Datos de entrada:** consulta Q-SIMPLE; nombres `salida/sinext1`, `salida/sinext2`, `salida/sinext3`.
- **Pasos:**
  1. Ejecutar Q-SIMPLE.
  2. Exportar a CSV escribiendo `sinext1`; a JSON escribiendo `sinext2`; a Excel escribiendo `sinext3`.
  3. Ejecutar `ls -la salida/ | grep sinext`.
  4. Ejecutar `file salida/sinext*` (o abrir cada uno con un editor de texto).
- **Resultado esperado:** se crean tres archivos sin error; el código no agrega extensión, así que el nombre final depende del `FileChooser` del sistema (en Windows suele agregar la del filtro; en Linux no). En todos los casos el contenido corresponde al formato elegido (`sinext3` o `sinext3.xlsx` es un ZIP que empieza con `50 4b`). Registrar el nombre real obtenido.

### DB-EXP-15 — JSON con caracteres que deben escaparse
- **Tipo:** Borde
- **Escenario:** comillas, saltos de línea y tabulaciones producen JSON válido.
- **Datos de entrada:** `SELECT id, nombre, nota FROM clientes WHERE id IN (2, 3, 5) ORDER BY id;`; archivo `salida/escapes.json`.
- **Pasos:**
  1. Ejecutar la consulta.
  2. Exportar a JSON como `escapes.json`.
  3. Ejecutar `grep nota salida/escapes.json`.
  4. Ejecutar `python3 -c "import json; [print(repr(f['nota'])) for f in json.load(open('salida/escapes.json', encoding='utf-8'))]"`.
- **Resultado esperado:** `grep` muestra `"nota": "Dijo \"hola\" y se fue"`, `"nota": "primera línea\nsegunda línea"` y `"nota": "tab\tseparado"` (cada uno en una sola línea física); `python3` no lanza error e imprime `'Dijo "hola" y se fue'`, `'primera línea\nsegunda línea'`, `'tab\tseparado'`.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-EXP-01 | | | | |
| DB-EXP-02 | | | | |
| DB-EXP-03 | | | | |
| DB-EXP-04 | | | | |
| DB-EXP-05 | | | | |
| DB-EXP-06 | | | | |
| DB-EXP-07 | | | | |
| DB-EXP-08 | | | | |
| DB-EXP-09 | | | | |
| DB-EXP-10 | | | | |
| DB-EXP-11 | | | | |
| DB-EXP-12 | | | | |
| DB-EXP-13 | | | | |
| DB-EXP-14 | | | | |
| DB-EXP-15 | | | | |
