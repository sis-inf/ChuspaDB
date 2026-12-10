# Plan de pruebas manuales: gestión de conexiones SQLite

## 1. Objetivo y alcance

**Objetivo:** verificar de extremo a extremo la gestión de conexiones SQLite en ChuspaDB: creación, prueba previa al guardado, persistencia en `conexiones.json`, reapertura tras reinicio y manejo de archivos inexistentes o corruptos.

**Cubierto (comportamiento vigente en `dev`):**

- Diálogo **Archivo → Nueva conexión** (`DialogoNuevaConexion.fxml`, `DialogoNuevaConexionController`): campos Nombre, Motor, Base de datos; botones Probar conexión, Guardar y Cancelar; validaciones del formulario.
- `ConexionDAOSQLite`: construcción de URL `jdbc:sqlite:<ruta>`, apertura y listado de tablas.
- `RepositorioConexionesJSON`: guardado, lectura y persistencia en `~/.chuspadb/conexiones.json`.
- Panel de árbol de conexiones: aparición de conexiones guardadas y apertura de una conexión.

**Fuera de alcance:**

- Conexiones MySQL y PostgreSQL (solo se verifica el habilitado/deshabilitado de campos al cambiar de motor).
- Modo portable (`portable.flag`) y ejecución desde JAR.
- Ejecución de consultas complejas, exportaciones, historial y estadísticas.
- Cifrado de contraseñas.
- Edición y eliminación **desde la interfaz**: en `dev` la UI no ofrece esas acciones; `actualizar` y `eliminar` existen solo en el repositorio. Los casos DB-SQLITE-08 y DB-SQLITE-09 documentan ese comportamiento y simulan el cambio sobre el JSON.

## 2. Entorno y precondiciones

- JDK 17+ y Maven 3.8+ (`java -version`, `mvn -version`).
- Código en la rama `dev` actualizada; arranque con `mvn javafx:run` desde la raíz del repositorio.
- Cliente `sqlite3` instalado (solo para preparar los archivos de prueba y verificar datos).
- No se requiere servidor externo.
- Estado limpio antes de empezar: cerrar la aplicación y respaldar o renombrar `~/.chuspadb/conexiones.json` (si no existe, no hay nada que hacer).
- Carpeta de trabajo: `~/chuspadb-pruebas/`.

Preparación de archivos:

```bash
mkdir -p ~/chuspadb-pruebas
# Guardar el script de la sección 3 como ~/chuspadb-pruebas/tienda.sql y luego:
sqlite3 ~/chuspadb-pruebas/tienda.db < ~/chuspadb-pruebas/tienda.sql
# Archivo corrupto (texto plano con extensión .db):
printf 'esto no es una base de datos SQLite\n' > ~/chuspadb-pruebas/corrupta.db
# Carpeta con espacios y tildes:
mkdir -p "$HOME/chuspadb-pruebas/carpeta con ñ y espacios"
cp ~/chuspadb-pruebas/tienda.db "$HOME/chuspadb-pruebas/carpeta con ñ y espacios/base año.db"
```

Rutas usadas en los casos (sustituir `<HOME>` por la ruta real del usuario):

| Alias | Ruta |
|---|---|
| EXISTENTE | `<HOME>/chuspadb-pruebas/tienda.db` |
| NUEVA | `<HOME>/chuspadb-pruebas/nueva.db` (no debe existir al iniciar) |
| CORRUPTA | `<HOME>/chuspadb-pruebas/corrupta.db` |
| SIN_CARPETA | `<HOME>/chuspadb-pruebas/no-existe/fantasma.db` |
| ESPECIAL | `<HOME>/chuspadb-pruebas/carpeta con ñ y espacios/base año.db` |

## 3. Insumos embebidos

Script DDL + DML (`tienda.sql`), listo para copiar:

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE clientes (
    id_cliente      INTEGER PRIMARY KEY,
    nombre          TEXT NOT NULL,
    email           TEXT,
    ciudad          TEXT,
    fecha_registro  TEXT NOT NULL
);

CREATE TABLE productos (
    id_producto  INTEGER PRIMARY KEY,
    nombre       TEXT NOT NULL,
    precio       REAL NOT NULL,
    stock        INTEGER NOT NULL DEFAULT 0,
    descripcion  TEXT
);

CREATE TABLE pedidos (
    id_pedido      INTEGER PRIMARY KEY,
    id_cliente     INTEGER NOT NULL,
    id_producto    INTEGER NOT NULL,
    cantidad       INTEGER NOT NULL,
    fecha_pedido   TEXT NOT NULL,
    fecha_entrega  TEXT,
    total          REAL NOT NULL,
    FOREIGN KEY (id_cliente)  REFERENCES clientes(id_cliente),
    FOREIGN KEY (id_producto) REFERENCES productos(id_producto)
);

INSERT INTO clientes (id_cliente, nombre, email, ciudad, fecha_registro) VALUES
 (1, 'José Pérez Núñez',   'jose.perez@example.com', 'Oruro',      '2026-01-15'),
 (2, 'María Ángeles Quispe','maria.quispe@example.com','La Paz',   '2026-02-03'),
 (3, 'Ñusta Condori',      NULL,                     'Cochabamba', '2026-03-21'),
 (4, 'Cooperativa El Cóndor','contacto@elcondor.example','Potosí', '2026-04-30');

INSERT INTO productos (id_producto, nombre, precio, stock, descripcion) VALUES
 (1, 'Martillo de carpintería', 45.50, 20, 'Mango de madera'),
 (2, 'Destornillador Phillips', 12.00, 100, NULL),
 (3, 'Cinta métrica 5 m',       18.75, 0,  'Sin stock temporal'),
 (4, 'Alicate universal',       32.90, 15, NULL);

INSERT INTO pedidos (id_pedido, id_cliente, id_producto, cantidad, fecha_pedido, fecha_entrega, total) VALUES
 (1, 1, 1, 2, '2026-05-02', '2026-05-05',  91.00),
 (2, 1, 2, 5, '2026-05-10', NULL,          60.00),
 (3, 2, 4, 1, '2026-06-01', '2026-06-03',  32.90),
 (4, 3, 3, 3, '2026-06-15', NULL,          56.25),
 (5, 4, 1, 10,'2026-07-01', '2026-07-08', 455.00);
```

Verificación rápida de la BD preparada:

```bash
sqlite3 ~/chuspadb-pruebas/tienda.db "SELECT COUNT(*) FROM clientes; SELECT COUNT(*) FROM pedidos;"
# Esperado: 4 y 5
```

## 4. Casos de prueba

Convenciones: **Probar** = botón "Probar conexión"; **Guardar** = botón "Guardar". El estado del diálogo se lee en la etiqueta de estado (✅ en verde, ❌ en rojo). Al iniciar cada caso, salvo indicación, la aplicación está abierta con un `conexiones.json` limpio.

### DB-SQLITE-01 — Crear conexión a archivo .db existente
- **Tipo:** Válido
- **Escenario:** guardar una conexión a una base SQLite que ya existe.
- **Datos de entrada:** Nombre `Tienda QA`; Motor `SQLITE`; Base de datos = EXISTENTE.
- **Pasos:**
  1. Ejecutar `mvn javafx:run`.
  2. Abrir **Archivo → Nueva conexión**.
  3. Verificar que el motor por defecto es `SQLITE`.
  4. Escribir el nombre y la ruta indicados.
  5. Pulsar **Guardar**.
- **Resultado esperado:** el diálogo se cierra sin errores; el árbol de conexiones muestra `Tienda QA`; `~/.chuspadb/conexiones.json` contiene una entrada con `"nombre": "Tienda QA"`.

### DB-SQLITE-02 — Probar conexión antes de guardar
- **Tipo:** Válido
- **Escenario:** la prueba de conexión no debe persistir nada.
- **Datos de entrada:** Nombre `Prueba previa`; Motor `SQLITE`; Base de datos = EXISTENTE.
- **Pasos:**
  1. Anotar si existe `~/.chuspadb/conexiones.json` y su contenido (`cat`).
  2. Abrir **Archivo → Nueva conexión** y completar los datos.
  3. Pulsar **Probar**.
  4. Sin pulsar Guardar, pulsar **Cancelar**.
  5. Comparar `conexiones.json` con lo anotado en el paso 1.
- **Resultado esperado:** la etiqueta muestra primero `⏳ Probando conexión...` y luego `✅ Conexión exitosa (N ms)`; el botón Probar se reactiva; tras Cancelar, `conexiones.json` no cambió y el árbol no muestra `Prueba previa`.

### DB-SQLITE-03 — Crear conexión a archivo .db nuevo
- **Tipo:** Válido
- **Escenario:** apuntar a un archivo que aún no existe en una carpeta existente.
- **Datos de entrada:** Nombre `BD nueva`; Motor `SQLITE`; Base de datos = NUEVA. Confirmar antes con `ls ~/chuspadb-pruebas/nueva.db` que no existe.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión** y completar los datos.
  2. Pulsar **Probar**.
  3. Pulsar **Guardar**.
  4. Ejecutar `ls -l ~/chuspadb-pruebas/nueva.db` (anotar si existe, no es criterio de aprobación).
  5. Abrir la conexión desde el árbol.
- **Resultado esperado:** Probar muestra `✅ Conexión exitosa`; Guardar agrega `BD nueva` al árbol y al JSON; la conexión se abre sin error y no lista tablas (base vacía).

### DB-SQLITE-04 — Reconectar tras reinicio y consultar datos
- **Tipo:** Válido
- **Escenario:** las conexiones guardadas sobreviven al cierre y se pueden reabrir.
- **Datos de entrada:** conexión `Tienda QA` del caso 01.
- **Pasos:**
  1. Cerrar la aplicación por completo.
  2. Volver a ejecutar `mvn javafx:run`.
  3. Verificar que `Tienda QA` aparece en el árbol sin volver a crearla.
  4. Abrir la conexión y revisar las tablas listadas.
  5. En el editor SQL ejecutar `SELECT nombre, ciudad FROM clientes ORDER BY id_cliente;`
- **Resultado esperado:** `Tienda QA` aparece tras el reinicio; se listan exactamente las tablas `clientes`, `productos` y `pedidos`; la consulta devuelve 4 filas, la primera `José Pérez Núñez | Oruro`, con tildes y `Ñ` visibles correctamente.

### DB-SQLITE-05 — Contenido de conexiones.json
- **Tipo:** Válido
- **Escenario:** el JSON refleja los datos de una conexión SQLite.
- **Datos de entrada:** conexión `Tienda QA` del caso 01.
- **Pasos:**
  1. Cerrar la aplicación.
  2. Ejecutar `cat ~/.chuspadb/conexiones.json`.
  3. Revisar los campos de la entrada.
- **Resultado esperado:** el archivo es un arreglo JSON indentado con la entrada `Tienda QA`; `tipoMotor` es `SQLITE`; `basedatos` es la ruta EXISTENTE; `id` es un UUID no vacío; `puerto` es `null`; `usarSSL` es `false`.

### DB-SQLITE-06 — Dos conexiones con el mismo nombre
- **Tipo:** Borde
- **Escenario:** el repositorio no valida unicidad de nombre.
- **Datos de entrada:** dos conexiones con Nombre `Duplicada` y Base de datos = EXISTENTE.
- **Pasos:**
  1. Crear y guardar la conexión `Duplicada`.
  2. Crear y guardar otra conexión con el mismo nombre y la misma ruta.
  3. Revisar el árbol y `conexiones.json`.
- **Resultado esperado:** ambas se guardan sin error; el JSON contiene dos entradas `Duplicada` con valores `id` distintos. Registrar el comportamiento observado como hallazgo si el equipo espera validación de unicidad.

### DB-SQLITE-07 — Ruta con espacios y caracteres UTF-8
- **Tipo:** Borde
- **Escenario:** la ruta contiene espacios, `ñ` y tilde.
- **Datos de entrada:** Nombre `Ruta especial`; Base de datos = ESPECIAL.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión** y completar los datos.
  2. Pulsar **Probar** y luego **Guardar**.
  3. Abrir la conexión y listar tablas.
  4. Cerrar la aplicación y revisar `conexiones.json`.
- **Resultado esperado:** Probar muestra `✅ Conexión exitosa`; se listan `clientes`, `productos` y `pedidos`; en el JSON `basedatos` conserva la ruta con `ñ`, `año` y espacios sin caracteres corruptos.

### DB-SQLITE-08 — Editar una conexión
- **Tipo:** Borde
- **Escenario:** la UI de `dev` no ofrece edición; se verifica y se simula el cambio sobre el JSON.
- **Datos de entrada:** conexión `Tienda QA`; nuevo nombre `Tienda QA editada`.
- **Pasos:**
  1. Con la app abierta, hacer clic derecho sobre `Tienda QA` en el árbol y revisar los menús de **Archivo**, **Editar** y contextuales; anotar si existe alguna opción de editar.
  2. Cerrar la aplicación.
  3. Editar `~/.chuspadb/conexiones.json` y cambiar solo el valor de `nombre` por `Tienda QA editada`.
  4. Ejecutar `mvn javafx:run`.
- **Resultado esperado:** no existe opción de edición en la UI (registrar el resultado real); tras reiniciar, el árbol muestra `Tienda QA editada` y la conexión se abre y lista las tablas sin error.

### DB-SQLITE-09 — Eliminar una conexión
- **Tipo:** Borde
- **Escenario:** igual que el caso 08, para eliminación.
- **Datos de entrada:** conexión `Duplicada` (cualquiera de las dos entradas).
- **Pasos:**
  1. Con la app abierta, revisar si existe alguna opción de eliminar (menú contextual, menús, tecla Supr) y anotar el resultado.
  2. Cerrar la aplicación y borrar del JSON una de las entradas `Duplicada` (mantener el JSON válido).
  3. Ejecutar `mvn javafx:run`.
  4. Ejecutar `ls -l ~/chuspadb-pruebas/tienda.db`.
- **Resultado esperado:** no existe opción de eliminar en la UI (registrar el resultado real); el árbol muestra una sola `Duplicada`; el archivo `tienda.db` sigue intacto.

### DB-SQLITE-10 — Nombre vacío
- **Tipo:** Inválido
- **Escenario:** formulario sin nombre.
- **Datos de entrada:** Nombre vacío (o solo espacios); Base de datos = EXISTENTE.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión**.
  2. Dejar Nombre vacío y completar la ruta.
  3. Pulsar **Probar**; luego pulsar **Guardar**.
- **Resultado esperado:** ambas acciones muestran `❌ El nombre de la conexión es obligatorio.`; el diálogo sigue abierto; no se agrega entrada a `conexiones.json`.

### DB-SQLITE-11 — Ruta de archivo vacía
- **Tipo:** Inválido
- **Escenario:** formulario sin archivo SQLite.
- **Datos de entrada:** Nombre `Sin archivo`; Base de datos vacía.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión**.
  2. Completar solo el nombre.
  3. Pulsar **Probar**; luego pulsar **Guardar**.
- **Resultado esperado:** ambas acciones muestran `❌ El archivo de SQLite es obligatorio.`; no se guarda ninguna entrada.

### DB-SQLITE-12 — Ruta con carpeta inexistente
- **Tipo:** Inválido
- **Escenario:** el directorio padre del archivo no existe.
- **Datos de entrada:** Nombre `Carpeta fantasma`; Base de datos = SIN_CARPETA.
- **Pasos:**
  1. Confirmar con `ls ~/chuspadb-pruebas/no-existe` que la carpeta no existe.
  2. Abrir **Archivo → Nueva conexión** y completar los datos.
  3. Pulsar **Probar**.
- **Resultado esperado:** la etiqueta muestra un mensaje que empieza por `❌ No se pudo conectar:` con el detalle del error de SQLite; el botón Probar se reactiva; la aplicación no se cierra ni se congela; no se crea la carpeta `no-existe`.

### DB-SQLITE-13 — Archivo corrupto
- **Tipo:** Inválido
- **Escenario:** el archivo existe pero no es una base SQLite.
- **Datos de entrada:** Nombre `Corrupta`; Base de datos = CORRUPTA.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión** y completar los datos.
  2. Pulsar **Probar** y anotar el mensaje exacto (el driver abre de forma perezosa; puede aparecer `✅`).
  3. Pulsar **Guardar** y abrir la conexión desde el árbol.
  4. Ejecutar `cat ~/chuspadb-pruebas/corrupta.db`.
- **Resultado esperado:** la aplicación no se cierra ni se congela; al abrir la conexión no se listan tablas y se muestra un mensaje de error visible (por ejemplo, que el archivo no es una base de datos); el contenido de `corrupta.db` queda idéntico al original.

### DB-SQLITE-14 — conexiones.json con contenido inválido
- **Tipo:** Borde
- **Escenario:** el archivo de persistencia está dañado.
- **Datos de entrada:** `conexiones.json` con el contenido `{esto no es json`.
- **Pasos:**
  1. Cerrar la aplicación y respaldar `conexiones.json`.
  2. Reemplazar su contenido por `{esto no es json`.
  3. Ejecutar `mvn javafx:run` y anotar el comportamiento (mensaje de error, lista vacía o fallo de arranque).
  4. Cerrar la aplicación y ejecutar `cat ~/.chuspadb/conexiones.json`.
  5. Restaurar el respaldo.
- **Resultado esperado:** la aplicación no sobrescribe silenciosamente el archivo: su contenido sigue siendo `{esto no es json` y no se pierden datos sin aviso. Registrar el comportamiento observado en el paso 3.

### DB-SQLITE-15 — Cambio de motor en el diálogo
- **Tipo:** Borde
- **Escenario:** habilitado y deshabilitado de campos según el motor.
- **Datos de entrada:** motores `SQLITE` y `MYSQL` en el combo.
- **Pasos:**
  1. Abrir **Archivo → Nueva conexión** y observar los campos con `SQLITE` seleccionado.
  2. Cambiar el motor a `MYSQL` y observar.
  3. Volver a `SQLITE` y observar.
- **Resultado esperado:** con `SQLITE`, Host, Puerto, Usuario, Password y SSL están deshabilitados y solo se edita la ruta; con `MYSQL` todos están habilitados; al volver a `SQLITE` se deshabilitan de nuevo.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-SQLITE-01 | | | | |
| DB-SQLITE-02 | | | | |
| DB-SQLITE-03 | | | | |
| DB-SQLITE-04 | | | | |
| DB-SQLITE-05 | | | | |
| DB-SQLITE-06 | | | | |
| DB-SQLITE-07 | | | | |
| DB-SQLITE-08 | | | | |
| DB-SQLITE-09 | | | | |
| DB-SQLITE-10 | | | | |
| DB-SQLITE-11 | | | | |
| DB-SQLITE-12 | | | | |
| DB-SQLITE-13 | | | | |
| DB-SQLITE-14 | | | | |
| DB-SQLITE-15 | | | | |
