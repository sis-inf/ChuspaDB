# Capítulo 14 — Solución de problemas y preguntas frecuentes

## Propósito y qué aprenderás en este capítulo

Este capítulo te ayuda a resolver los problemas más comunes al usar ChuspaDB: cuando no puedes
conectarte, cuando una consulta falla o cuando algo parece no responder. Para cada caso verás qué
mensaje aparece en pantalla, qué significa y qué hacer.

Al terminar sabrás:

- dónde aparecen los avisos de error en ChuspaDB;
- cómo resolver una conexión rechazada, un archivo SQLite bloqueado, credenciales incorrectas, errores
  de sintaxis y consultas que no terminan;
- dónde están los archivos de registro (logs) que conviene adjuntar al pedir ayuda.

**Requisitos previos:** tener ChuspaDB abierto y haber leído los capítulos sobre crear una conexión y
ejecutar consultas.

### Dónde aparecen los errores

ChuspaDB avisa de un problema en tres lugares:

| Lugar | Cuándo aparece | Ejemplo de texto |
|---|---|---|
| Ventana emergente de error | Al abrir una conexión que falla, al ejecutar sin conexión o al exportar | Título «Error de conexión», encabezado «No se pudo abrir la conexión» |
| Mensaje rojo dentro del diálogo «Nueva conexión» | Al pulsar **Probar conexión** o **Guardar** con datos incorrectos | «❌ No se pudo conectar: Credenciales incorrectas o acceso no autorizado.» |
| Panel de resultados y barra de estado | Cuando una consulta SQL falla | «Error en consulta SQL: …» reemplaza a «Listo» en el panel de resultados, y el detalle se repite en la barra inferior |

Así se ve una ventana emergente de error:

![Ventana de error «Sin conexión» con el encabezado «No existe conexión activa», un icono rojo con una equis, el texto «Abra una conexión primero» y el botón Aceptar](./captura-01-dialogo-error.png)

- **Barra de título («Sin conexión»):** el tipo de problema.
- **Encabezado («No existe conexión activa»), junto al icono rojo:** qué ocurrió.
- **Texto inferior («Abra una conexión primero»):** qué hacer para resolverlo.
- **Botón Aceptar:** cierra el aviso. Mientras la ventana siga abierta no podrás usar la ventana
  principal; si ChuspaDB parece no responder, comprueba que no haya un aviso detrás de ella.

La **barra de estado** es la franja gris al pie de la ventana. De izquierda a derecha muestra: la
conexión activa (o «Sin conexión»), el tiempo de la última consulta (por ejemplo «12 ms»), las filas
(por ejemplo «3 filas») y un mensaje libre donde se escriben los errores.

Así se ve cuando una consulta falla:

![Ventana principal de ChuspaDB con la consulta «SELEC * FROM clientes;» en el editor y el error de sintaxis de SQLite en el panel de resultados y en la barra de estado](./captura-02-barra-estado-fallo.png)

- **Editor (arriba, al centro):** la consulta con el error. `FROM` está resaltado en azul, pero `SELEC`
  no, porque no es una palabra clave válida.
- **Panel de resultados (debajo del editor):** muestra «Error en consulta SQL: [SQLITE_ERROR]…» y la
  tabla queda vacía, con el texto «Tabla sin columnas». Si el mensaje no cabe, aparece cortado.
- **Barra de estado (abajo):** la conexión activa (`tienda`), el tiempo («0 ms») y el mensaje:
  `[SQLITE_ERROR] SQL error or missing database (near "SELEC": syntax error)`.
- **Estadísticas de la sesión (derecha):** cada fallo suma uno en «Queries fallidas».
- **Árbol (izquierda):** la conexión aparece como un texto largo que empieza por `Conexion{id=…` y
  contiene su nombre. Al abrirla se despliega su esquema (`main` en SQLite).

## Explicación detallada paso a paso

### 1. Conexión rechazada (el servidor no responde)

Síntoma: al pulsar **Probar conexión** aparece «❌ No se pudo conectar: No se pudo establecer la
conexión con el servidor.», o al hacer doble clic en una conexión guardada aparece la ventana
«Error de conexión» con el texto «No se pudo establecer la conexión con MySQL en '…'» (o PostgreSQL).

1. Comprueba que el servidor de base de datos esté encendido (servicio MySQL o PostgreSQL iniciado).
2. Abre de nuevo **Archivo → Nueva conexión...** (o el botón **+** del panel izquierdo) y revisa
   **Host** y **Puerto**. Los puertos habituales son `3306` para MySQL y `5432` para PostgreSQL.
3. El puerto debe ser un número entre 1 y 65535; si no, el diálogo muestra «❌ El puerto debe estar
   entre 1 y 65535.» o «❌ El puerto debe ser un número válido.».
4. Pulsa **Probar conexión**. Mientras prueba verás «⏳ Probando conexión...». Si todo está bien
   aparece en verde «✅ Conexión exitosa (N ms)».

Ten en cuenta cómo se ve el diálogo «Nueva conexión»:

- Un mensaje largo puede aparecer cortado, por ejemplo «No se pudo conectar: No se pudo establecer la
  conexió...».
- Según el sistema, los símbolos ❌, ⏳ y ✅ pueden no mostrarse. Guíate por el color del texto: rojo es
  error y verde es éxito.
- En **Motor**, la opción elegida se muestra con un texto como `TipoMotor{MYSQL, nombreVisi...`. Es
  normal: fíjate en el nombre del motor que aparece después de la llave.

### 2. Archivo SQLite bloqueado

Síntoma: una consulta de escritura (`INSERT`, `UPDATE`, `DELETE`) termina con un mensaje que contiene
`database is locked` en el panel de resultados y en la barra de estado.

1. Cierra cualquier otro programa que tenga abierto el mismo archivo `.db` (otro gestor, un script o
   una segunda ventana de ChuspaDB).
2. Espera a que termine la consulta anterior: ChuspaDB ejecuta una consulta a la vez y el botón
   **Ejecutar (Ctrl+Enter)** queda deshabilitado mientras gira el indicador de progreso.
3. Vuelve a pulsar **Ejecutar (Ctrl+Enter)**.
4. Si el archivo está en una carpeta compartida o de solo lectura, cópialo a una carpeta tuya y crea
   una conexión nueva apuntando a la copia.

### 3. Credenciales incorrectas

Síntoma: «❌ No se pudo conectar: Credenciales incorrectas o acceso no autorizado.» en el diálogo de
conexión, o un mensaje con `Access denied for user` (MySQL) o `password authentication failed`
(PostgreSQL) en la ventana de error.

1. Abre **Archivo → Nueva conexión...**.
2. Escribe de nuevo **Usuario** y **Password**; revisa mayúsculas y espacios al final.
3. En PostgreSQL la contraseña es obligatoria: si la dejas vacía la conexión se rechaza.
4. Pulsa **Probar conexión** y, cuando veas «✅ Conexión exitosa», pulsa **Guardar**.

Para SQLite no hacen falta usuario ni contraseña: esos campos aparecen deshabilitados al elegir el
motor SQLITE.

### 4. Error de sintaxis o tabla inexistente

Síntoma: tras ejecutar, el panel de resultados queda vacío y muestra «Error en consulta SQL:» seguido
de un texto como `[SQLITE_ERROR] SQL error or missing database (near "SELEC": syntax error)` o
`no such table: clientes`. La barra de estado repite el detalle; léelo allí si en el panel aparece
cortado.

1. Lee la palabra que aparece después de `near`: allí está el error (por ejemplo `SELEC` en lugar de
   `SELECT`).
2. Corrige la consulta en el editor. Las palabras clave bien escritas se resaltan con color; si una
   palabra clave no cambia de color, probablemente está mal escrita.
3. Si el mensaje dice que la tabla no existe, revisa el nombre en el árbol de la izquierda (puedes
   buscarlo en «Buscar tablas o esquemas...»).
4. Pulsa **Ejecutar (Ctrl+Enter)** otra vez.

### 5. Consulta sin respuesta

Síntoma: el indicador de progreso sigue girando y el botón **Ejecutar (Ctrl+Enter)** sigue
deshabilitado.

1. Espera: las consultas sobre tablas grandes pueden tardar. La interfaz sigue respondiendo porque la
   consulta se ejecuta en segundo plano.
2. Si tarda demasiado, revisa que la consulta tenga un `WHERE` o un `LIMIT`; por ejemplo
   `SELECT * FROM ventas LIMIT 100;`.
3. Si el servidor dejó de responder, la consulta termina con un error de conexión. Comprueba el
   servidor como en el punto 1 y vuelve a abrir la conexión con doble clic en el árbol.

### 6. Otros avisos que puedes ver

- **«Sin conexión — No existe conexión activa — Abra una conexión primero»**: ejecutaste una consulta
  sin abrir antes una conexión. Haz doble clic sobre una conexión del árbol de la izquierda.
- **«Consulta inválida — La sentencia SQL está vacía»**: el editor está vacío.
- **El error sigue en la barra de estado aunque la consulta nueva funcionó**: el mensaje anterior no se
  borra solo. Para saber si la última consulta salió bien, mira el panel de resultados: si dice, por
  ejemplo, «3 filas afectadas (74 ms)», terminó sin errores.
- **Un `SELECT` no muestra filas**: si lo ejecutaste junto con otras sentencias (por ejemplo, después de
  un `CREATE TABLE` y un `INSERT`), el panel solo indica las filas afectadas. Deja únicamente el `SELECT`
  en el editor y ejecútalo de nuevo.
- **«El archivo de SQLite es obligatorio.»**: en el diálogo de conexión falta la ruta en **Base de datos**.
- **«El nombre de la conexión es obligatorio.»**: falta el campo **Nombre**.

### 7. Dónde encontrar los logs para pedir ayuda

ChuspaDB guarda un registro de lo que hace y de cada error en:

```
~/.ChuspaDB/logs/chuspadb.log
```

(`~` es tu carpeta personal; en Windows, `C:\Users\<tu usuario>\.ChuspaDB\logs\chuspadb.log`).

- Los registros de días anteriores (o de más de 10 MB) se guardan aparte como
  `chuspadb.AAAA-MM-DD.N.log` y se conservan 14 días.
- Cada línea empieza con fecha y hora y el nivel (`INFO`, `WARN`, `ERROR`). Busca las líneas `ERROR`
  cercanas a la hora del problema.
- Al pedir ayuda, adjunta ese archivo y describe qué estabas haciendo. Antes de compartirlo, revisa que
  no contenga datos privados de tus tablas.

Tus conexiones guardadas están en otra carpeta: `~/.chuspadb/conexiones.json`. No compartas ese archivo:
incluye las contraseñas de tus conexiones.

## Ejemplos completos de principio a fin

### Ejemplo 1: consulta sin conexión activa

Datos de entrada:

| Campo | Valor |
|---|---|
| Consulta | `SELECT 1` |
| Nombre | `tienda` |
| Motor | `SQLITE` |
| Base de datos | la ruta completa de tu archivo, por ejemplo `/home/ana/tienda.db` |

Pasos:

1. Abre ChuspaDB. La barra de estado muestra «Sin conexión».
2. Escribe `SELECT 1` en el editor y pulsa **Ejecutar (Ctrl+Enter)**.
3. Resultado obtenido: aparece la ventana «Sin conexión» con «No existe conexión activa» y «Abra una
   conexión primero» (primera captura de este capítulo). Pulsa **Aceptar**.
4. Abre **Archivo → Nueva conexión...** y completa los campos con los valores de la tabla.
5. Pulsa **Probar conexión**. Resultado obtenido: en verde, «✅ Conexión exitosa (N ms)».
6. Pulsa **Guardar**. El diálogo se cierra y la conexión aparece en el árbol, dentro de **Conexiones**.
7. Haz doble clic sobre la conexión. Resultado obtenido: se despliega `main` y la barra de estado cambia
   de «Sin conexión» a `tienda`. Ya puedes ejecutar consultas.

### Ejemplo 2: error de sintaxis en SQLite

Datos de entrada: la conexión `tienda` del ejemplo 1, ya abierta, y una tabla `clientes` creada con estas
sentencias, ejecutadas de una en una:

```sql
CREATE TABLE clientes (id INTEGER PRIMARY KEY, nombre TEXT);
INSERT INTO clientes (nombre) VALUES ('Ana'), ('Luis'), ('Rosa');
```

Pasos:

1. Escribe en el editor: `SELEC * FROM clientes;`
2. Pulsa **Ejecutar (Ctrl+Enter)**.
3. Resultado obtenido: el panel de resultados queda sin filas y muestra «Error en consulta SQL:» con el
   detalle `near "SELEC": syntax error`; la barra de estado repite el detalle (segunda captura de este
   capítulo).
4. Corrige a `SELECT * FROM clientes;` y ejecuta de nuevo.
5. Resultado obtenido: la tabla muestra las 3 filas de `clientes`, el panel indica «3 filas (N ms)» y la
   barra de estado muestra el tiempo y «3 filas». El mensaje del error anterior puede seguir escrito en
   la barra de estado; ya no corresponde a esta consulta.

## Errores frecuentes y consejos prácticos

| Problema | Causa habitual | Cómo resolverlo |
|---|---|---|
| «Credenciales incorrectas o acceso no autorizado.» | Usuario o contraseña mal escritos | Reescribe ambos campos y usa **Probar conexión** antes de **Guardar** |
| «No se pudo establecer la conexión con el servidor.» | Servidor apagado, host o puerto incorrectos | Inicia el servicio y revisa host y puerto (3306 MySQL, 5432 PostgreSQL) |
| `database is locked` | Otro programa usa el mismo archivo SQLite | Cierra el otro programa y vuelve a ejecutar |
| «No existe conexión activa» | Se ejecutó sin abrir una conexión | Doble clic sobre la conexión en el árbol |
| `syntax error` | Palabra clave mal escrita o falta una coma | Lee la palabra después de `near` y corrígela |
| El indicador de progreso no se detiene | Consulta muy pesada o servidor sin respuesta | Agrega `WHERE` o `LIMIT`; revisa el servidor |

Consejos:

- Usa siempre **Probar conexión** antes de **Guardar** una conexión nueva.
- ChuspaDB pide confirmación antes de un `DELETE`, un `DROP` o un `UPDATE` sin `WHERE`; léela con calma.
  Un `UPDATE` con `WHERE` se ejecuta sin preguntar, así que revísalo antes.
- Si un error se repite, copia el texto exacto de la barra de estado y adjunta `chuspadb.log` al
  pedir ayuda.

## Navegación del manual

- [Índice del manual](../README.md)
- [Capítulo anterior: Atajos, temas y personalización](../13-atajos-temas-y-personalizacion/README.md)
- [Capítulo siguiente: Índice del manual](../README.md)
