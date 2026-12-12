# Checklist ejecutable de interfaz gráfica JavaFX

> **Propósito:** planificar una ejecución manual reproducible de la interfaz de ChuspaDB. Este documento no contiene resultados de ejecución ni certifica que los comportamientos esperados ya se cumplan.

## Objetivo y alcance

Verificar la interfaz gráfica cargada al ejecutar `mvn javafx:run` sobre la rama `dev`, el diálogo de nueva conexión, los diálogos de confirmación y error, y los selectores de exportación. La ejecución principal utiliza únicamente una base SQLite local y no requiere servidores externos.

### Vistas FXML cubiertas

| Vista | Ruta exacta | Casos |
|---|---|---|
| Ventana principal | `src/main/resources/fxml/VentanaPrincipal.fxml` | DB-CHK-GUI-01, 14 y 19 |
| Diálogo de nueva conexión | `src/main/resources/fxml/DialogoNuevaConexion.fxml` | DB-CHK-GUI-03, 04 y 05 |
| Árbol de conexiones | `src/main/resources/fxml/PanelArbolConexiones.fxml` | DB-CHK-GUI-01, 05 y 15 |
| Editor SQL | `src/main/resources/fxml/PanelEditorSQL.fxml` | DB-CHK-GUI-01, 02 y 06–10 |
| Resultado de consulta | `src/main/resources/fxml/PanelResultadoQuery.fxml` | DB-CHK-GUI-01, 06, 08, 12 y 13 |
| Estadísticas de sesión | `src/main/resources/fxml/PanelEstadisticas.fxml` | DB-CHK-GUI-01 y 16 |
| Barra de estado | `src/main/resources/fxml/BarraEstado.fxml` | DB-CHK-GUI-01, 02, 05 y 06 |
| Historial de queries | `src/main/resources/fxml/PanelHistorial.fxml` | DB-CHK-GUI-17 |
| Información de tabla | `src/main/resources/fxml/PanelInfoTabla.fxml` | DB-CHK-GUI-18 |

En la implementación revisada de `dev`, `App.java` carga la ventana principal, el árbol, el editor, los resultados, las estadísticas y la barra de estado; abre además el diálogo de nueva conexión. `PanelHistorial.fxml` y `PanelInfoTabla.fxml` existen, pero no se cargan desde `App.java`. Los casos 17 y 18 documentan esa limitación y obligan a registrar como **Bloqueado** su validación visual funcional si siguen sin ser accesibles; no deben marcarse como aprobados solo porque sus archivos FXML existan.

### Fuera de esta suite

- Pruebas unitarias o de integración de DAO, persistencia, importadores y exportadores.
- Pruebas de rendimiento, concurrencia, accesibilidad exhaustiva o empaquetado nativo.
- Conexiones MySQL/PostgreSQL, salvo que una ejecución posterior agregue casos específicos con sus propios servidores y credenciales de laboratorio.
- Correcciones de código: cualquier fallo confirmado se reporta en un issue `bug` independiente.

## Entorno y precondiciones

1. **Código:** rama `dev` actualizada y sin cambios locales. Registrar previamente `git rev-parse HEAD`.
2. **Herramientas:** JDK 17 o superior, Maven 3.8 o superior y una sesión gráfica con JavaFX operativo. Comprobar:
   ```bash
   java -version
   mvn -version
   ```
3. **Arranque:** desde la raíz del repositorio:
   ```bash
   mvn javafx:run
   ```
4. **Resolución inicial recomendada:** 1280 × 800 píxeles o superior. Para el caso de redimensionado se usará también 900 × 650.
5. **Datos locales:** utilizar exclusivamente una conexión llamada `GUI SQLite 1566` y uno de estos archivos, según el sistema operativo:
   - Linux/macOS: `/tmp/chuspadb-gui-1566/productos.db`.
   - Windows: `C:\Temp\chuspadb-gui-1566\productos.db`.

   Crear primero el directorio padre. El archivo SQLite puede no existir al inicio; no se debe señalar una base de datos personal o de producción.
6. **Aislamiento:** ejecutar preferiblemente en un perfil de sistema operativo desechable. ChuspaDB puede guardar la conexión en `.chuspadb/conexiones.json`; no borrar ni sobrescribir la configuración personal del ejecutor.
7. **Estado inicial:** cerrar otras instancias de ChuspaDB. Salvo que un caso indique lo contrario, iniciar sin conexión activa y con el editor vacío.
8. **Evidencias:** capturar la ventana completa y, cuando sea necesario, el texto del mensaje. Para salidas de consola, copiar el texto real. Ocultar contraseñas, rutas personales y datos sensibles. Usar nombres como `DB-CHK-GUI-01-arranque.png`.
9. **Registro:** un caso pasa únicamente cuando se cumplen todos los resultados esperados. Si no se puede ejecutar por una limitación del entorno o porque la vista no está integrada, usar **Bloqueado** y explicar la causa. Cada fallo confirmado requiere un issue `bug` enlazado en la columna correspondiente.

## Casos de prueba

### DB-CHK-GUI-01 — Arranque y composición de la ventana principal

- **ID:** `DB-CHK-GUI-01`
- **Tipo:** `Válido`
- **Escenario:** La aplicación abre la ventana principal y monta los seis componentes disponibles al inicio.
- **Datos de entrada concretos:** comando `mvn javafx:run`; ventana a 1280 × 800 o superior.
- **Pasos de ejecución:**
  1. Ejecutar el comando desde la raíz de `dev`.
  2. Esperar a que aparezca la ventana `ChuspaDB` sin interactuar con otros controles.
  3. Revisar los menús, los tres sectores centrales y el pie de ventana.
  4. Capturar la ventana completa y conservar cualquier error de consola.
- **Resultado esperado verificable:** aparecen los menús `Archivo`, `Sesión` y `Ayuda`; el árbol con `Conexiones`; el editor con `Ejecutar (Ctrl+Enter)` y `Limpiar`; resultados con `Listo` y `Exportar CSV...` deshabilitado; estadísticas con cinco valores en cero; y la barra inferior con `Sin conexión`. No hay excepción de carga FXML ni controles superpuestos.

### DB-CHK-GUI-02 — Ejecutar sin conexión activa y cerrar la alerta

- **ID:** `DB-CHK-GUI-02`
- **Tipo:** `Inválido`
- **Escenario:** Una consulta válida no se ejecuta cuando no existe conexión activa y el usuario recibe un error legible.
- **Datos de entrada concretos:** SQL `SELECT 1 AS id;`; sin abrir ninguna conexión.
- **Pasos de ejecución:**
  1. Iniciar la aplicación y pegar el SQL en el editor.
  2. Pulsar `Ejecutar (Ctrl+Enter)`.
  3. Leer el título, encabezado y detalle de la alerta.
  4. Cerrar la alerta con `Aceptar`/`OK` y comprobar el estado del editor.
- **Resultado esperado verificable:** se abre una alerta de error con título `Sin conexión`, encabezado `No existe conexión activa` y detalle `Abra una conexión primero`; se puede cerrar; el indicador de progreso desaparece y el botón Ejecutar vuelve a estar habilitado. La barra de estado permanece visible y la aplicación sigue respondiendo.

### DB-CHK-GUI-03 — Abrir y cerrar Nueva conexión desde ambos accesos

- **ID:** `DB-CHK-GUI-03`
- **Tipo:** `Válido`
- **Escenario:** El diálogo modal Nueva conexión abre desde el menú y desde el botón `+`, y cierra sin guardar.
- **Datos de entrada concretos:** accesos `Archivo > Nueva conexión...` y botón `+`; botón `Cancelar` y botón de cierre `X` de la ventana.
- **Pasos de ejecución:**
  1. Abrir `Archivo > Nueva conexión...`.
  2. Intentar activar otro control de la ventana principal mientras el diálogo esté abierto.
  3. Pulsar `Cancelar`.
  4. Abrir el diálogo con el botón `+` del árbol.
  5. Cerrarlo con la `X` de su barra de título.
- **Resultado esperado verificable:** el diálogo muestra `Nueva conexión`, motor `SQLITE`, los campos Nombre, Host, Puerto, Base de datos, Usuario y Password, y los botones Probar conexión, Guardar y Cancelar. Es modal respecto de la principal. Ambos métodos de cierre devuelven el foco a la principal, no aparece una conexión nueva y no queda una ventana bloqueada.

### DB-CHK-GUI-04 — Validación legible del formulario de conexión

- **ID:** `DB-CHK-GUI-04`
- **Tipo:** `Inválido`
- **Escenario:** El formulario rechaza datos obligatorios ausentes y puertos inválidos sin cerrar el diálogo.
- **Datos de entrada concretos:** Nombre `GUI inválida`; Base de datos vacía para SQLite; para MySQL usar Host `127.0.0.1`, Base de datos `prueba`, Usuario `gui`, Password vacío y probar Puerto `abc` y después `0`.
- **Pasos de ejecución:**
  1. Abrir Nueva conexión, dejar Nombre vacío y pulsar `Guardar`.
  2. Escribir `GUI inválida`, mantener SQLite y Base de datos vacía, y pulsar `Guardar`.
  3. Seleccionar `MYSQL`, completar Nombre y Base de datos, dejar Host vacío y pulsar `Guardar`.
  4. Completar Host y Usuario con los datos indicados, escribir Puerto `abc` y pulsar `Guardar`.
  5. Sustituir el puerto por `0` y pulsar `Guardar`.
  6. Pulsar `Cancelar`.
- **Resultado esperado verificable:** se muestran, en orden, los mensajes `El nombre de la conexión es obligatorio.`, `El archivo de SQLite es obligatorio.`, `El host es obligatorio.`, `El puerto debe ser un número válido.` y `El puerto debe estar entre 1 y 65535.`. Cada mensaje cabe en el área de estado, es legible y no contiene una traza Java. El diálogo permanece abierto hasta Cancelar y no guarda ninguna conexión.

### DB-CHK-GUI-05 — Guardar y abrir una conexión SQLite local

- **ID:** `DB-CHK-GUI-05`
- **Tipo:** `Válido`
- **Escenario:** Una conexión SQLite válida se guarda, aparece en el árbol y puede abrirse sin servidor externo.
- **Datos de entrada concretos:** Nombre `GUI SQLite 1566`; Motor `SQLITE`; Base de datos `/tmp/chuspadb-gui-1566/productos.db` en Linux/macOS o `C:\Temp\chuspadb-gui-1566\productos.db` en Windows.
- **Pasos de ejecución:**
  1. Abrir Nueva conexión y completar los tres datos indicados.
  2. Comprobar qué campos quedan deshabilitados para SQLite.
  3. Pulsar `Guardar` y localizar la conexión en el árbol.
  4. Hacer doble clic sobre `GUI SQLite 1566` y esperar a que termine la apertura.
  5. Capturar el árbol, el editor y la barra de estado.
- **Resultado esperado verificable:** Host, Puerto, Usuario y Password están deshabilitados para SQLite; Base de datos permanece habilitada. Guardar cierra el diálogo y agrega exactamente una conexión con ese nombre. Al abrirla, el editor y la barra inferior muestran `GUI SQLite 1566`, ya no figura `Sin conexión` como conexión activa y no aparece una alerta de error.

### DB-CHK-GUI-06 — Consulta de lectura, tabla de resultados y barra de estado

- **ID:** `DB-CHK-GUI-06`
- **Tipo:** `Válido`
- **Escenario:** Una lectura SQLite muestra columnas y filas, habilita exportación y actualiza los indicadores.
- **Datos de entrada concretos:** conexión del caso 05 abierta; SQL `SELECT 1 AS id, 'Teclado' AS nombre, 89.99 AS precio;`.
- **Pasos de ejecución:**
  1. Pegar el SQL y pulsar Ejecutar.
  2. Esperar a que desaparezca el indicador de progreso.
  3. Revisar encabezados, única fila, etiqueta de resultados y barra inferior.
- **Resultado esperado verificable:** la tabla contiene las columnas `id`, `nombre` y `precio`, con una fila `1 | Teclado | 89.99`. La etiqueta de resultados indica `1 filas` y un tiempo en ms; la barra inferior muestra `1 filas` y un tiempo no negativo. Exportar está habilitado, Ejecutar vuelve a estar habilitado y no hay alerta de error.

### DB-CHK-GUI-07 — Atajo Ctrl+Enter y botón Limpiar

- **ID:** `DB-CHK-GUI-07`
- **Tipo:** `Válido`
- **Escenario:** El atajo documentado ejecuta una sola vez la consulta y Limpiar vacía solamente el editor.
- **Datos de entrada concretos:** SQL `SELECT 2 AS id;`; teclas `Ctrl` + `Enter` simultáneas, con el foco dentro del editor.
- **Pasos de ejecución:**
  1. Con SQLite abierto, pegar el SQL y colocar el cursor en el editor.
  2. Pulsar `Ctrl+Enter` una sola vez y esperar el resultado.
  3. Observar el número de filas y el incremento de Total de queries.
  4. Pulsar el botón `Limpiar`.
- **Resultado esperado verificable:** Ctrl+Enter produce una tabla de una fila y una columna `id` con valor `2`; no abre dos ejecuciones ni incrementa Total de queries más de una vez. Limpiar deja el editor vacío, conserva visible el último resultado y no cierra la conexión.

### DB-CHK-GUI-08 — Error SQL legible y recuperación de la interfaz

- **ID:** `DB-CHK-GUI-08`
- **Tipo:** `Inválido`
- **Escenario:** Un error de sintaxis se comunica sin bloquear la aplicación ni dejar controles de progreso activos.
- **Datos de entrada concretos:** conexión SQLite abierta; SQL `SELEC 1;`.
- **Pasos de ejecución:**
  1. Sustituir el contenido del editor por el SQL inválido.
  2. Pulsar Ejecutar y esperar la respuesta.
  3. Revisar la etiqueta del panel de resultados y la consola.
  4. Ejecutar después `SELECT 3 AS recuperacion;`.
- **Resultado esperado verificable:** el panel de resultados muestra un mensaje no vacío que comienza con `Error` e incluye el detalle SQL devuelto por SQLite; Exportar queda deshabilitado. El indicador de progreso desaparece y Ejecutar se rehabilita. La consulta de recuperación muestra una fila con valor `3`, sin necesidad de reiniciar.

### DB-CHK-GUI-09 — Cancelar UPDATE sin WHERE

- **ID:** `DB-CHK-GUI-09`
- **Tipo:** `Borde`
- **Escenario:** La confirmación de una operación potencialmente destructiva permite cancelar sin modificar datos.
- **Datos de entrada concretos:** ejecutar antes `CREATE TABLE IF NOT EXISTS productos (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, precio REAL, stock INTEGER);` y `INSERT INTO productos(nombre, precio, stock) VALUES ('GUI-09', 10.0, 7);`; probar `UPDATE productos SET stock = 0 WHERE nombre = 'GUI-09';` como control y después `UPDATE productos SET stock = 0;` sin WHERE.
- **Pasos de ejecución:**
  1. Con SQLite abierto, ejecutar por separado CREATE e INSERT.
  2. Ejecutar el UPDATE con WHERE como control.
  3. Restablecer el valor con `UPDATE productos SET stock = 7 WHERE nombre = 'GUI-09';`.
  4. Escribir el UPDATE sin WHERE y pulsar Ejecutar.
  5. En la confirmación, pulsar `Cancelar`.
  6. Ejecutar `SELECT stock FROM productos WHERE nombre = 'GUI-09' ORDER BY id DESC LIMIT 1;`.
- **Resultado esperado verificable:** el UPDATE sin WHERE abre una confirmación con título `Confirmar ejecución`, advertencia `PELIGRO`, el SQL completo y las opciones `Ejecutar sin WHERE` y `Cancelar`. Cancelar cierra el diálogo, no ejecuta la sentencia y la consulta final devuelve `7`. La interfaz queda disponible.

### DB-CHK-GUI-10 — Confirmar DELETE y cerrar el diálogo

- **ID:** `DB-CHK-GUI-10`
- **Tipo:** `Válido`
- **Escenario:** Una operación destructiva se ejecuta únicamente después de una confirmación explícita.
- **Datos de entrada concretos:** tabla del caso 09; `INSERT INTO productos(nombre, precio, stock) VALUES ('GUI-10', 20.0, 3);`; SQL destructivo `DELETE FROM productos;`.
- **Pasos de ejecución:**
  1. Ejecutar el INSERT indicado.
  2. Escribir `DELETE FROM productos;` y pulsar Ejecutar.
  3. Comprobar que la confirmación muestra ese SQL y pulsar `OK` una vez.
  4. Esperar el resultado y ejecutar `SELECT COUNT(*) AS restantes FROM productos;`.
- **Resultado esperado verificable:** antes de ejecutar aparece una sola confirmación modal con título `Confirmar ejecución` y aviso de operación destructiva; OK la cierra y devuelve el control a la principal. El resultado indica un número de filas afectadas mayor o igual a uno y la consulta final devuelve `0`. Si aparece una segunda confirmación para la misma acción, el caso falla y debe registrarse.

### DB-CHK-GUI-11 — Abrir y cerrar Acerca de

- **ID:** `DB-CHK-GUI-11`
- **Tipo:** `Válido`
- **Escenario:** El diálogo informativo Acerca de muestra los datos de la aplicación y se cierra correctamente.
- **Datos de entrada concretos:** menú `Ayuda > Acerca de...`; botón `Aceptar`/`OK` y, en una segunda apertura, tecla `Esc`.
- **Pasos de ejecución:**
  1. Abrir `Ayuda > Acerca de...`.
  2. Leer título, encabezado, versión y licencia.
  3. Cerrar con `Aceptar`/`OK`.
  4. Abrir nuevamente y cerrar con `Esc`.
- **Resultado esperado verificable:** aparece un diálogo con título `Acerca de`, encabezado `ChuspaDB` y contenido `Versión: 0.1.0` y `Licencia: MIT`. Ambos cierres funcionan, no modifican la consulta ni la conexión y la ventana principal vuelve a responder.

### DB-CHK-GUI-12 — Abrir y cancelar los selectores CSV, JSON y Excel

- **ID:** `DB-CHK-GUI-12`
- **Tipo:** `Borde`
- **Escenario:** Los tres selectores modales de guardado abren desde un resultado válido y Cancelar no crea archivos.
- **Datos de entrada concretos:** resultado de `SELECT 1 AS id, 'Teclado' AS nombre;`; nombres propuestos `cancelar-1566.csv`, `cancelar-1566.json` y `cancelar-1566.xlsx`.
- **Pasos de ejecución:**
  1. Ejecutar la consulta y pulsar `Exportar CSV...`.
  2. Elegir `Exportar a CSV...`, escribir el nombre CSV en el selector y pulsar Cancelar.
  3. Repetir con `Exportar a JSON...` y el nombre JSON.
  4. Repetir con `Exportar a Excel...` y el nombre XLSX.
  5. Comprobar el directorio elegido y el estado del botón Exportar.
- **Resultado esperado verificable:** cada opción abre su selector con filtro `*.csv`, `*.json` o `*.xlsx`, respectivamente. Cancelar cierra cada selector sin crear los tres archivos, sin alerta de error y sin borrar la tabla. El botón Exportar permanece disponible para el resultado existente.

### DB-CHK-GUI-13 — Paginación y límite de 101 filas

- **ID:** `DB-CHK-GUI-13`
- **Tipo:** `Borde`
- **Escenario:** La tabla pagina 101 filas sin repetir la consulta y respeta los límites de navegación.
- **Datos de entrada concretos:** ejecutar en SQLite:
  ```sql
  SELECT x AS id, 'Producto ' || x AS nombre
  FROM (
    WITH RECURSIVE n(x) AS (
      SELECT 1 UNION ALL SELECT x + 1 FROM n WHERE x < 101
    )
    SELECT x FROM n
  );
  ```
- **Pasos de ejecución:**
  1. Ejecutar el SQL con `Filas por página` en `50`.
  2. Revisar la primera página y pulsar `Siguiente`.
  3. Ir a la tercera página y contar sus filas.
  4. Cambiar el tamaño a `100` y revisar las páginas disponibles.
  5. Intentar pulsar Anterior en la primera página y Siguiente en la última.
- **Resultado esperado verificable:** con tamaño 50 se muestran `Página 1 de 3`, `Página 2 de 3` y `Página 3 de 3`; la última contiene una sola fila, `101 | Producto 101`. Con tamaño 100 hay dos páginas y la segunda contiene una fila. Anterior está deshabilitado en la primera página y Siguiente en la última. El resultado total sigue indicando `101 filas` y no aumenta Total de queries al navegar.

### DB-CHK-GUI-14 — Divisores y redimensionado de la ventana

- **ID:** `DB-CHK-GUI-14`
- **Tipo:** `Borde`
- **Escenario:** Los SplitPane y la ventana permiten ajustar el espacio sin ocultar permanentemente controles esenciales.
- **Datos de entrada concretos:** ventana inicial 1280 × 800; redimensionar a 900 × 650; consulta visible `SELECT 1 AS id;`.
- **Pasos de ejecución:**
  1. Ejecutar la consulta para tener contenido en resultados.
  2. Arrastrar hacia la derecha el divisor entre árbol y editor, y después devolverlo a una posición intermedia.
  3. Mover el divisor entre editor y resultados hacia abajo y devolverlo.
  4. Mover el divisor entre resultados y estadísticas, si está visible, y restaurarlo.
  5. Redimensionar la ventana a 900 × 650 y después restaurar 1280 × 800.
- **Resultado esperado verificable:** los divisores se arrastran sin saltos ni cierre de paneles; árbol, editor, resultados y estadísticas vuelven a una disposición usable. En ambos tamaños los menús y la barra inferior permanecen visibles, el texto no queda superpuesto y es posible volver a Ejecutar y Exportar.

### DB-CHK-GUI-15 — Búsqueda y refresco del árbol

- **ID:** `DB-CHK-GUI-15`
- **Tipo:** `Válido`
- **Escenario:** El filtro localiza y restaura la conexión guardada, y Refrescar conserva una interfaz utilizable.
- **Datos de entrada concretos:** conexión `GUI SQLite 1566`; búsquedas `GUI SQLite` y `sin-coincidencia-1566`.
- **Pasos de ejecución:**
  1. Escribir `GUI SQLite` en `Buscar tablas o esquemas...`.
  2. Sustituir el texto por `sin-coincidencia-1566`.
  3. Borrar por completo el filtro.
  4. Pulsar el botón `↺` y repetir la búsqueda `GUI SQLite`.
  5. Borrar nuevamente el filtro.
- **Resultado esperado verificable:** la primera búsqueda conserva visible `GUI SQLite 1566`; la segunda no muestra esa conexión; al borrar el filtro reaparece una sola vez. Refrescar no duplica la conexión ni genera una alerta, y el filtro vuelve a encontrarla.

### DB-CHK-GUI-16 — Estadísticas y Limpieza de sesión

- **ID:** `DB-CHK-GUI-16`
- **Tipo:** `Válido`
- **Escenario:** Las estadísticas reflejan una ejecución y el menú Limpiar estadísticas restablece todos los indicadores.
- **Datos de entrada concretos:** SQL `SELECT 42 AS respuesta;`; menú `Sesión > Limpiar estadísticas`.
- **Pasos de ejecución:**
  1. Anotar los cinco valores actuales de Estadísticas de la sesión.
  2. Ejecutar la consulta una vez y esperar la actualización.
  3. Abrir `Sesión > Limpiar estadísticas`.
  4. Revisar nuevamente los cinco valores y el resultado de la consulta.
- **Resultado esperado verificable:** después de ejecutar, Total de queries y Queries exitosas aumentan exactamente en uno; Tiempo promedio es un valor no negativo y Máximo de filas retornadas es al menos uno. Después de limpiar, Total, Exitosas, Fallidas y Máximo de filas muestran `0`, y Tiempo promedio muestra `0 ms`. La limpieza no cierra la conexión ni borra el editor.

### DB-CHK-GUI-17 — Integración de PanelHistorial

- **ID:** `DB-CHK-GUI-17`
- **Tipo:** `Borde`
- **Escenario:** Determinar si la vista Historial de queries es accesible en la aplicación integrada, sin confundir la existencia del FXML con una funcionalidad disponible.
- **Datos de entrada concretos:** desde la raíz del repositorio, `grep -n "PanelHistorial" src/main/java/edu/sisinf/estante/App.java || true` y `grep -n "Historial de queries" src/main/resources/fxml/PanelHistorial.fxml`.
- **Pasos de ejecución:**
  1. Con la ventana principal abierta, buscar visualmente el título `Historial de queries` y su botón Limpiar.
  2. Ejecutar los dos comandos y guardar sus salidas reales.
  3. Si no existe acceso visual, registrar la limitación; si ya existe, comprobar apertura, lista vacía `Sin historial` y Limpiar.
- **Resultado esperado verificable:** en la implementación revisada, el FXML contiene `Historial de queries`, pero el primer comando no produce salida y la ventana principal no ofrece esa vista. En ese estado, la validación visual funcional se registra como **Bloqueado**, con ambas evidencias; no se marca Pasa. Si una versión posterior de `dev` sí integra el panel, deben verificarse sus controles y actualizarse el resultado real observado.

### DB-CHK-GUI-18 — Integración de PanelInfoTabla

- **ID:** `DB-CHK-GUI-18`
- **Tipo:** `Borde`
- **Escenario:** Determinar si la vista de información de tabla es accesible y si muestra sus cuatro columnas.
- **Datos de entrada concretos:** desde la raíz del repositorio, `grep -n "PanelInfoTabla" src/main/java/edu/sisinf/estante/App.java || true` y `grep -nE 'Nombre|Tipo|Nullable|Default' src/main/resources/fxml/PanelInfoTabla.fxml`.
- **Pasos de ejecución:**
  1. Con SQLite abierto y una tabla creada, buscar en la ventana el rótulo `Selecciona una tabla` o `Tabla: productos`.
  2. Seleccionar el nodo de tabla si existe.
  3. Ejecutar los dos comandos y guardar sus salidas reales.
  4. Si el panel está disponible, comprobar las columnas Nombre, Tipo, Nullable y Default; si no lo está, registrar la limitación.
- **Resultado esperado verificable:** en la implementación revisada, el FXML contiene las cuatro columnas, pero el primer comando no produce salida y `App.java` no crea nodos de tabla ni conecta este panel. En ese estado, la validación visual funcional se registra como **Bloqueado**, con evidencia; no se marca Pasa. Si una versión posterior lo integra, seleccionar `productos` debe actualizar el título y mostrar las columnas sin controles superpuestos.

### DB-CHK-GUI-19 — Cierre desde Archivo > Salir

- **ID:** `DB-CHK-GUI-19`
- **Tipo:** `Válido`
- **Escenario:** El cierre de la aplicación termina la interfaz sin dejar diálogos ni procesos visibles bloqueados.
- **Datos de entrada concretos:** menú `Archivo > Salir`; todos los diálogos cerrados antes de iniciar el caso.
- **Pasos de ejecución:**
  1. Abrir un resultado sencillo con `SELECT 1 AS id;`.
  2. Seleccionar `Archivo > Salir`.
  3. Observar la ventana y la terminal desde la que se ejecutó Maven.
  4. Volver a ejecutar `mvn javafx:run` para comprobar que el arranque sigue disponible.
- **Resultado esperado verificable:** Salir cierra la ventana principal y cualquier diálogo asociado; la terminal recupera el control o muestra la finalización normal de Maven sin una excepción de cierre. Una nueva ejecución abre ChuspaDB correctamente.

## Plantilla de registro de resultados

Copiar una fila por cada ID ejecutado. No reemplazar el resultado real por el esperado. En `Evidencia`, enlazar la captura o salida guardada; en `Bug (#)`, enlazar el issue `bug` correspondiente o escribir `N/A` si no aplica.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
|  |  |  |  |  |
