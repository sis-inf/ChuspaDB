# Plan de pruebas manuales: árbol de conexiones, esquemas e información de tablas

Documento de planificación. Este archivo **no ejecuta** las pruebas: define qué probar, con qué datos y qué resultado se espera. La ejecución la realiza otra persona en un issue aparte y registra los resultados en `tests/reportes/ejecucion-explorador-arbol-y-esquemas.md`.

## 1. Objetivo y alcance

### 1.1 Objetivo

Verificar de forma manual que el explorador de ChuspaDB muestra correctamente las conexiones guardadas, los esquemas de cada conexión, las tablas de cada esquema y la información estructural de una tabla (columnas, tipos, clave primaria, claves foráneas y nulabilidad).

### 1.2 Funcionalidades cubiertas

| Funcionalidad | Pantalla / ruta en la aplicación | Clase principal |
| --- | --- | --- |
| Crear y guardar una conexión | Botón `+` del panel izquierdo, diálogo "Nueva conexión" | `DialogoNuevaConexionController` |
| Abrir una conexión | Panel izquierdo, nodo de conexión bajo la raíz "Conexiones", doble clic | `PanelArbolConexionesController`, `App.abrirConexion` |
| Listar esquemas | Hijos del nodo de la conexión abierta | `ExploradorEsquemas.listarEsquemas` |
| Listar tablas de un esquema | Hijos del nodo de esquema | `ExploradorEsquemas.listarTablas` |
| Información de tabla | Panel de información de tabla (zona central), al hacer clic en una tabla | `PanelInfoTablaController`, `ExploradorEsquemas.getColumnas`, `getClavesForaneas` |
| Refrescar el árbol | Botón `↺` del panel izquierdo | `PanelArbolConexionesController` |
| Buscar en el árbol | Campo "Buscar tablas o esquemas..." | `PanelArbolConexionesController` |
| Mensajes de estado y error del árbol | Nodos `(cargando...)`, `(conectando...)`, `(sin elementos)`, `(Error ...)` | `PanelArbolConexionesController` |

### 1.3 Fuera de alcance

- Editor y ejecución de consultas SQL, resultados de consultas y exportación.
- Edición de datos de las tablas (INSERT, UPDATE, DELETE desde la interfaz).
- Vistas, índices, disparadores y procedimientos almacenados (el explorador solo lista objetos de tipo `TABLE`).
- Rendimiento y pruebas de carga (bases con miles de tablas).
- Pruebas automatizadas (JUnit); este plan es solo manual.
- Cifrado SSL real contra servidores remotos y autenticación avanzada.
- Eliminación de conexiones (botón `−`), salvo lo necesario para dejar el entorno limpio.

### 1.4 Nota sobre el estado de la implementación

Al redactar este plan, en la rama `dev` el flujo implementado de forma visible llega hasta la conexión y sus esquemas. La carga de nodos de tabla en el árbol, el clic sobre una tabla (`setOnTablaClick`) y el llenado de `PanelInfoTabla` pueden no estar conectados todavía en `App.java`. Además, `PanelInfoTabla` define las columnas Nombre, Tipo, Nullable y Default; no tiene columna específica para PK ni FK.

Por eso cada caso indica el **Resultado esperado** según el requerimiento. Si al ejecutar se comprueba que la funcionalidad aún no existe, la persona que ejecuta debe registrar el caso como **Falla** (o **Bloqueado** si impide continuar), adjuntar evidencia y abrir un issue de tipo bug. No debe modificar el resultado esperado para que "pase".

## 2. Entorno y precondiciones

### 2.1 Software

| Elemento | Requisito |
| --- | --- |
| JDK | 25 (compatible con JavaFX 27) |
| Maven | 3.8 o superior |
| Sistema operativo | Windows 10/11, Linux o macOS (registrar cuál se usó) |
| Git | Cualquier versión reciente, para anotar el commit probado |
| Herramienta SQLite | CLI `sqlite3` o DB Browser for SQLite, para preparar el archivo de datos |

### 2.2 Arranque de la aplicación

1. Clonar el repositorio y situarse en la rama `dev` actualizada.
2. Anotar el commit probado con `git rev-parse --short HEAD`.
3. En la raíz del proyecto ejecutar `mvn javafx:run`.
4. Verificar que se abre la ventana principal con el panel de conexiones a la izquierda.

### 2.3 Base de datos de prueba

No se necesita servidor externo: se usa un archivo SQLite local, salvo el caso opcional que lo indique. Crear una carpeta de trabajo (por ejemplo `C:\pruebas\chuspadb` en Windows o `~/pruebas-chuspadb` en Linux/macOS) y dentro el archivo `explorador.db` con este script (`sqlite3 explorador.db < preparar.sql`):

```sql
CREATE TABLE clientes (
  id INTEGER PRIMARY KEY,
  nombre TEXT NOT NULL,
  email TEXT,
  fecha_registro TEXT DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE productos (
  id INTEGER PRIMARY KEY,
  nombre TEXT NOT NULL,
  precio REAL,
  stock INTEGER DEFAULT 0
);
CREATE TABLE pedidos (
  id INTEGER PRIMARY KEY,
  cliente_id INTEGER NOT NULL REFERENCES clientes(id),
  producto_id INTEGER REFERENCES productos(id),
  cantidad INTEGER NOT NULL
);
CREATE TABLE sin_pk (
  dato TEXT,
  valor INTEGER
);
CREATE TABLE "mi tabla" (
  id INTEGER PRIMARY KEY,
  "columna con espacio" TEXT
);
CREATE TABLE "tabla-ñandú" (
  id INTEGER PRIMARY KEY,
  descripción TEXT
);
CREATE TABLE "order" (
  id INTEGER PRIMARY KEY,
  "group" TEXT
);
INSERT INTO clientes (nombre, email) VALUES ('Ana', 'ana@example.com'), ('Luis', NULL);
INSERT INTO productos (nombre, precio, stock) VALUES ('Lapiz', 1.5, 100), ('Cuaderno', 12.0, 40);
````

Además, para el caso de base vacía, **no crear** el archivo `vacia.db`: la aplicación lo crea al conectar (el controlador SQLite crea un archivo nuevo y vacío si la ruta es válida).

### 2.4 Precondiciones generales

- Cada caso parte de la aplicación recién abierta, salvo que diga lo contrario.
- Existe al menos una conexión SQLite guardada llamada `Explorador-SQLite` que apunta a `explorador.db` (se crea en DB-EXPL-01).
- Para volver a un estado limpio entre ejecuciones se usa el perfil temporal de la sección 2.6; nunca se eliminan conexiones ni archivos de `~/.chuspadb`.
- Los casos marcados como opcionales de MySQL o PostgreSQL requieren un servidor local con una base `prueba` y un usuario con permisos de lectura. Si no se dispone de él, se registran como **Bloqueado**.

### 2.5 Convenciones

- **Tipo**: Válido (flujo normal), Borde (límite o situación poco habitual) o Inválido (dato o situación errónea que debe manejarse con un mensaje).
- `RUTA` representa la carpeta de trabajo de la sección 2.3.

### 2.6 Aislamiento del perfil de la aplicación

ChuspaDB guarda las conexiones en `<user.home>/.chuspadb/conexiones.json`. Para no borrar ni modificar las conexiones reales de quien ejecuta las pruebas, **nunca** se eliminan conexiones ni archivos de ese directorio. Se usa un perfil temporal:

1. Crear una carpeta vacía, por ejemplo `~/perfil-pruebas-chuspadb` (en Windows, `C:\perfil-pruebas-chuspadb`).
2. Arrancar la aplicación indicando esa carpeta como directorio de usuario:
   `JAVA_TOOL_OPTIONS="-Duser.home=$HOME/perfil-pruebas-chuspadb" mvn -Dmaven.repo.local="$HOME/.m2/repository" javafx:run`
3. Comprobar que las conexiones reales no aparecen en el árbol y que se creó `perfil-pruebas-chuspadb/.chuspadb/`.
4. Al terminar, cerrar la aplicación y borrar solo la carpeta `perfil-pruebas-chuspadb`.
5. Si el perfil temporal no funciona, hacer una copia de `~/.chuspadb` antes de probar y restaurarla al final.

## 3. Casos de prueba

### DB-EXPL-01 — Crear y abrir una conexión SQLite válida

- **Tipo:** Válido
- **Escenario:** El usuario guarda una conexión a un archivo SQLite existente y la abre.
- **Datos de entrada:** Nombre `Explorador-SQLite`; Motor `SQLite`; Base de datos `RUTA/explorador.db`.
- **Pasos:**
  1. Abrir la aplicación con `mvn javafx:run`.
  2. Pulsar el botón `+` del panel de conexiones.
  3. Escribir `Explorador-SQLite` en Nombre y la ruta completa de `explorador.db` en Base de datos.
  4. Pulsar "Probar conexión".
  5. Pulsar "Guardar".
  6. Hacer doble clic sobre el nodo `Explorador-SQLite`.
- **Resultado esperado:** "Probar conexión" informa éxito; el diálogo se cierra; la conexión aparece bajo la raíz "Conexiones"; tras el doble clic aparece brevemente `(conectando...)` y luego los hijos de la conexión, sin mensajes de error.

### DB-EXPL-02 — Listar los esquemas de una conexión SQLite

- **Tipo:** Válido
- **Escenario:** Una conexión SQLite abierta debe mostrar un único esquema lógico.
- **Datos de entrada:** Conexión `Explorador-SQLite` ya guardada.
- **Pasos:**
  1. Hacer doble clic sobre `Explorador-SQLite`.
  2. Observar los hijos del nodo.
- **Resultado esperado:** Se muestra exactamente un esquema llamado `main`. No aparecen nodos duplicados ni nodos de error.

### DB-EXPL-03 — Listar las tablas de un esquema

- **Tipo:** Válido
- **Escenario:** Al expandir el esquema `main` se muestran todas las tablas del archivo.
- **Datos de entrada:** `explorador.db` con 7 tablas (sección 2.3).
- **Pasos:**
  1. Abrir la conexión `Explorador-SQLite`.
  2. Expandir el nodo `main`.
  3. Contar y anotar los nombres de las tablas mostradas.
- **Resultado esperado:** Aparecen exactamente 7 tablas: `clientes`, `productos`, `pedidos`, `sin_pk`, `mi tabla`, `tabla-ñandú` y `order`. Ningún nodo adicional (no se muestran tablas internas `sqlite_*`). Mientras se carga puede verse `(cargando...)`, que debe desaparecer.

### DB-EXPL-04 — Columnas, tipos, PK y nulabilidad en PanelInfoTabla

- **Tipo:** Válido
- **Escenario:** Al seleccionar la tabla `productos` se muestra su estructura.
- **Datos de entrada:** Tabla `productos(id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, precio REAL, stock INTEGER DEFAULT 0)`.
- **Pasos:**
  1. Abrir `Explorador-SQLite` y expandir `main`.
  2. Hacer clic sobre la tabla `productos`.
  3. Leer el título del panel de información y la tabla de columnas.
- **Resultado esperado:** El panel indica `Tabla: productos` y lista 4 columnas en este orden: `id` (INTEGER, identificada como clave primaria), `nombre` (TEXT, Nullable `No`), `precio` (REAL, Nullable `Sí`), `stock` (INTEGER, Nullable `Sí`, Default `0`). La clave primaria de `id` debe ser reconocible en el panel; si el panel no tiene ninguna indicación de PK, registrar la observación.

### DB-EXPL-05 — Claves foráneas de una tabla

- **Tipo:** Válido
- **Escenario:** La tabla `pedidos` referencia a `clientes` y `productos`.
- **Datos de entrada:** Tabla `pedidos(id, cliente_id NOT NULL → clientes.id, producto_id → productos.id, cantidad NOT NULL)`.
- **Pasos:**
  1. Seleccionar la tabla `pedidos` en el árbol.
  2. Revisar las columnas y buscar la información de claves foráneas.
- **Resultado esperado:** Se muestran las 4 columnas con sus tipos y nulabilidad (`cliente_id` No, `producto_id` Sí, `cantidad` No). Se identifica que `cliente_id` apunta a `clientes` y `producto_id` a `productos`.

### DB-EXPL-06 — Tabla sin clave primaria

- **Tipo:** Borde
- **Escenario:** Una tabla sin PK no debe provocar error ni marcar columnas como PK.
- **Datos de entrada:** Tabla `sin_pk(dato TEXT, valor INTEGER)`.
- **Pasos:**
  1. Seleccionar la tabla `sin_pk`.
  2. Revisar la lista de columnas.
- **Resultado esperado:** Se muestran 2 columnas (`dato` TEXT, `valor` INTEGER), ambas Nullable `Sí`, ninguna marcada como clave primaria ni foránea. No aparece mensaje de error.

### DB-EXPL-07 — Refrescar tras CREATE TABLE

- **Tipo:** Válido
- **Escenario:** Se crea una tabla desde fuera de la aplicación y se comprueba que el árbol la refleja tras refrescar.
- **Datos de entrada:** Sentencia `CREATE TABLE nueva_prueba (id INTEGER PRIMARY KEY, nota TEXT);` ejecutada con `sqlite3 explorador.db`.
- **Pasos:**
  1. Con `Explorador-SQLite` abierta y `main` expandido, anotar la lista de tablas.
  2. Sin cerrar la aplicación, ejecutar el `CREATE TABLE` en una terminal contra `explorador.db`.
  3. Pulsar el botón `↺`.
  4. Volver a abrir la conexión (doble clic) y expandir `main` si el árbol se colapsó.
- **Resultado esperado:** La tabla `nueva_prueba` aparece en la lista (ahora 8 tablas) y las demás siguen presentes. Si `↺` solo recarga la lista de conexiones guardadas y no los metadatos, registrar si la tabla aparece al reabrir la conexión.

### DB-EXPL-08 — Refrescar tras DROP TABLE

- **Tipo:** Válido
- **Escenario:** Se elimina una tabla externamente y deja de mostrarse tras refrescar.
- **Datos de entrada:** Sentencia `DROP TABLE nueva_prueba;` (tabla creada en DB-EXPL-07).
- **Pasos:**
  1. Ejecutar el `DROP TABLE` en la terminal contra `explorador.db`.
  2. Pulsar `↺` y reabrir la conexión si hace falta.
  3. Expandir `main`.
- **Resultado esperado:** `nueva_prueba` ya no aparece; las otras 7 tablas siguen. Si el usuario había dejado seleccionada `nueva_prueba`, el panel de información no debe quedar bloqueado: debe mostrar un mensaje de error comprensible o volver a "Selecciona una tabla", nunca cerrar la aplicación.

### DB-EXPL-09 — Base de datos vacía, sin tablas

- **Tipo:** Borde
- **Escenario:** Una conexión a un archivo SQLite recién creado no tiene tablas.
- **Datos de entrada:** Nombre `Vacia-SQLite`; Base de datos `RUTA/vacia.db` (archivo que aún no existe).
- **Pasos:**
  1. Crear la conexión `Vacia-SQLite` con el botón `+` y guardar.
  2. Hacer doble clic sobre `Vacia-SQLite`.
  3. Expandir `main`.
- **Resultado esperado:** Se muestra el esquema `main` y, al expandirlo, un único nodo informativo `(sin elementos)`. No hay errores, y hacer clic sobre ese nodo no abre ningún panel de tabla.

### DB-EXPL-10 — Tablas con nombres especiales

- **Tipo:** Borde
- **Escenario:** Nombres con espacio, caracteres no ASCII, guion y palabras reservadas SQL.
- **Datos de entrada:** Tablas `mi tabla` (columna `columna con espacio`), `tabla-ñandú` (columna `descripción`) y `order` (columna `group`).
- **Pasos:**
  1. Expandir `main` en `Explorador-SQLite`.
  2. Hacer clic sobre `mi tabla`; anotar el título y las columnas.
  3. Repetir con `tabla-ñandú`.
  4. Repetir con `order`.
- **Resultado esperado:** Los tres nombres se muestran exactamente como están definidos, sin truncar ni alterar tildes, `ñ` ni espacios. Para cada una el panel indica `Tabla: <nombre>` y lista sus 2 columnas (`id` y la columna especial). No aparece el mensaje `Error: Nombre de tabla inválido.` ni errores de sintaxis SQL.



### DB-EXPL-11 — Conexión SQLite con ruta inexistente

- **Tipo:** Inválido
- **Escenario:** Se intenta conectar a un archivo SQLite que no existe en disco.
- **Datos de entrada:** Ruta `C:\no_existe\fantasma.db` (o `/tmp/no_existe/fantasma.db` en Linux/macOS).
- **Pasos:**
  1. Abrir el diálogo de nueva conexión SQLite.
  2. Escribir la ruta indicada.
  3. Intentar conectar y expandir el nodo resultante.
- **Resultado esperado:** La aplicación no se cierra ni lanza excepción sin controlar. Se muestra un mensaje de error de conexión o el nodo no se puede expandir, y no se crea ningún esquema ni tabla en el árbol.

---

## 4. Plantilla de registro de resultados

Copiar esta tabla en `tests/reportes/ejecucion-explorador-arbol-y-esquemas.md` y completarla durante la ejecución.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|----|----------------|-------------------------------|-----------|---------|
| DB-EXPL-01 |  |  |  |  |
| DB-EXPL-02 |  |  |  |  |
| DB-EXPL-03 |  |  |  |  |
| DB-EXPL-04 |  |  |  |  |
| DB-EXPL-05 |  |  |  |  |
| DB-EXPL-06 |  |  |  |  |
| DB-EXPL-07 |  |  |  |  |
| DB-EXPL-08 |  |  |  |  |
| DB-EXPL-09 |  |  |  |  |
| DB-EXPL-10 |  |  |  |  |
| DB-EXPL-11 |  |  |  |  |
