# Plan de pruebas manuales: modo portable y configuración de aplicación

## Objetivo y alcance

Validar la selección del directorio de configuración, su creación y la lectura y
persistencia de conexiones de ChuspaDB en ejecución estándar y portable.

Plan basado en `dev`, commit `7ae867dd3e745e414616aa19d1b5c79ef4f888e2`.
El ejecutor debe registrar el SHA realmente probado después de la fusión y
contrastar cualquier cambio posterior antes de ejecutar.

Implementación revisada:

- `src/main/java/edu/sisinf/estante/config/ConfiguracionApp.java`:
  `directorioHome()`, `archivoConexiones()` y `asegurarDirectorioHome()`.
- `src/main/java/edu/sisinf/estante/dao/RepositorioConexionesJSON.java`:
  `listar()`, `guardar()` y escritura del JSON.
- `src/main/java/edu/sisinf/estante/App.java`: arranque, carga del árbol y guardado.
- `src/main/resources/fxml/VentanaPrincipal.fxml`,
  `PanelArbolConexiones.fxml` y `DialogoNuevaConexion.fxml`:
  ventana «ChuspaDB», árbol de conexiones y menú Archivo > Nueva conexión… > Guardar.
- `src/main/java/edu/sisinf/estante/controller/DialogoNuevaConexionController.java`:
  construcción de la configuración de una conexión.

Rutas y comportamiento vigentes:

| Elemento | Comportamiento que debe comprobarse |
| --- | --- |
| Configuración estándar | `<user.home>/.chuspadb/` |
| Conexiones estándar | `<user.home>/.chuspadb/conexiones.json` |
| Configuración portable | `<directorio del JAR>/.chuspadb/` |
| Activación portable | `portable.flag` existente junto al JAR que contiene `ConfiguracionApp`; desde clases con `mvn javafx:run` no se activa |
| Creación inicial | Se crea el directorio; no necesariamente `conexiones.json`, que se escribe al guardar |
| Lectura sin archivo, con `[]` o con `null` | Lista de conexiones vacía |
| Lectura de JSON corrupto o archivo vacío | `ErrorPersistencia` con mensaje `Error al leer conexiones`; no recuperación silenciosa |

**Diferencia documental:** el README menciona `.ChuspaDB`, pero la constante
`APP_DIRECTORY` de la implementación es `.chuspadb` (minúsculas). Los resultados
se contrastan con el código. No modificar el README en este issue.
`logback.xml` utiliza por separado `<user.home>/.ChuspaDB/logs`; la existencia de
esa ruta de logs no implica que las conexiones se hayan escrito allí, ni que
el modo portable deba trasladar también los logs.

Por «preferencias conservadas» esta suite entiende los datos efectivamente
persistidos de las conexiones: nombre, motor, archivo SQLite y opciones del
modelo (`usarSSL`, `etiquetas`). No se presupone un panel de preferencias,
persistencia de temas, tamaño de ventana ni atajos: no se identificó tal
mecanismo en las clases revisadas.

Fuera de alcance: corregir código o dependencias, probar MySQL/PostgreSQL,
consultas DML, importación/exportación, historial/favoritos, migración automática
entre los dos directorios, cifrado de credenciales y empaquetado multiplataforma.
No se requiere ningún servidor externo.

## Entorno y precondiciones

1. Otra persona distinta al autor ejecutará el plan **solo después de que este
   archivo esté fusionado en `dev`**.
2. Registrar sistema operativo y arquitectura, `java -version`, `mvn -version`,
   `git rev-parse HEAD` y fecha de ejecución. Requisitos del issue: JDK 17+,
   Maven 3.8+, sesión gráfica capaz de abrir JavaFX y SQLite local.
   Verificar también compatibilidad y disponibilidad de las versiones declaradas
   en el `pom.xml` del SHA probado: los mínimos no garantizan por sí solos que
   las dependencias de ese commit puedan resolverse o ejecutarse.
3. Usar un clon limpio de `dev`, una cuenta/entorno de prueba y un directorio
   temporal propio. **Nunca borrar o alterar la configuración personal.**
   Ejecutar una sola instancia; cerrar la aplicación antes de editar JSON,
   cambiar el flag o iniciar el siguiente caso.
4. Los comandos siguientes son para Bash en Linux/macOS, desde la raíz del clon.
   Se necesita Python 3 únicamente para preparar SQLite y comprobar JSON.
   En otro sistema, registrar los comandos equivalentes y rutas absolutas usadas;
   no presentar una ejecución en WSL como prueba de la aplicación nativa Windows.
5. Preparar el laboratorio (fuera del repositorio):

   ```bash
   LAB="$(mktemp -d /tmp/chuspadb-cfg-XXXXXX)"
   HOME_PRUEBA="$LAB/home"
   JAR_DIR="$LAB/portable"
   mkdir -p "$HOME_PRUEBA" "$JAR_DIR" "$LAB/datos" "$LAB/otro-directorio"
   export LAB HOME_PRUEBA JAR_DIR
   python3 - <<'PY'
   import os, sqlite3
   from pathlib import Path
   db = Path(os.environ['LAB']) / 'datos' / 'cfg-prueba.db'
   with sqlite3.connect(db) as c:
       c.execute('CREATE TABLE cfg_control (id INTEGER PRIMARY KEY, valor TEXT)')
       c.execute("INSERT INTO cfg_control VALUES (1, 'CFG-1563')")
   print('SQLite de prueba:', db)
   PY
   ```

6. Ejecutar primero el arranque requerido desde `dev`:

   ```bash
   JDK_JAVA_OPTIONS="-Duser.home=$HOME_PRUEBA" mvn javafx:run
   ```

   `JDK_JAVA_OPTIONS` se hereda por los procesos Java, incluido el que abre Maven
   para JavaFX; no basta con cambiar el `user.home` solo de Maven. Estos ejemplos
   usan una ruta temporal sin espacios. No cambiar el `pom.xml` para aislar datos.
   Al aislar el home Maven puede descargar dependencias a un repositorio nuevo.

7. Para los casos con JAR, cerrar la aplicación y construir desde el mismo SHA:

   ```bash
   mvn -DskipTests package
   test -f target/chuspadb-0.1.0-shaded.jar
   cp target/chuspadb-0.1.0-shaded.jar "$JAR_DIR/ChuspaDB.jar"
   ```

   El `pom.xml` revisado genera el JAR `shaded` con
   `edu.sisinf.chuspadb.Launcher` en su manifiesto; no usar el JAR sin dependencias.
   Si cambia la versión del proyecto, registrar el nombre real del artefacto.
   `-DskipTests` no significa que las pruebas hayan pasado.

8. Usar estos dos comandos de arranque donde los casos lo indiquen:

   ```bash
   # Inicio M: desde la raíz del clon
   JDK_JAVA_OPTIONS="-Duser.home=$HOME_PRUEBA" mvn javafx:run

   # Inicio J: desde la raíz del clon, salvo que el caso cambie el directorio
   java "-Duser.home=$HOME_PRUEBA" -jar "$JAR_DIR/ChuspaDB.jar"
   ```

9. Si fallan descarga de dependencias, compilación, empaquetado o apertura por
   requisitos gráficos/nativos, adjuntar la salida real y marcar los casos
   afectados **Bloqueado**. No corregir otros archivos ni sustituir versiones
   dentro de esta suite. Registrar un bug por cada fallo de producto confirmado;
   no confundir una instalación local incompleta con un bug de ChuspaDB.

10. Datos reutilizables: el siguiente payload debe escribirse **con la app
    cerrada**, en el archivo indicado por cada caso. El script imprime el
    contenido exacto, sustituyendo únicamente la ruta absoluta del SQLite:

    ```bash
    python3 - <<'PY'
    import json, os
    from pathlib import Path
    datos = [{
        'id': 'cfg-1563-01', 'nombre': 'CFG_REINICIO_SQLITE',
        'host': '', 'puerto': None,
        'basedatos': str(Path(os.environ['LAB']) / 'datos' / 'cfg-prueba.db'),
        'usuario': '', 'password': '', 'tipoMotor': 'SQLITE',
        'usarSSL': False, 'etiquetas': ['cfg-1563', 'manual']
    }]
    destino = Path(os.environ['LAB']) / 'conexion-valida.json'
    destino.write_text(json.dumps(datos, ensure_ascii=False, indent=2), encoding='utf-8')
    print(destino.read_text(encoding='utf-8'))
    PY
    ```

    Ninguna contraseña real debe aparecer en evidencias. Para comprobar un JSON:
    `python3 -m json.tool RUTA_DEL_ARCHIVO`. Para capturar integridad de cualquier
    archivo antes/después: `python3 -c "import hashlib,pathlib,sys;
    print(hashlib.sha256(pathlib.Path(sys.argv[1]).read_bytes()).hexdigest())"
    RUTA_DEL_ARCHIVO` (escribirlo en una sola línea).

## Casos de prueba

### DB-CFG-01 — Arranque estándar y creación inicial

- **Tipo:** Válido.
- **Escenario:** primera ejecución sin configuración en el home aislado.
- **Datos de entrada concretos:** home `$HOME_PRUEBA`; directorio
  `$HOME_PRUEBA/.chuspadb` inicialmente ausente; sin flag; inicio M.
- **Pasos de ejecución:**
  1. Confirmar que el home temporal no contiene `.chuspadb` y que no hay flag en
     `target/classes` (si lo hubiera, moverlo al laboratorio, sin commitearlo).
  2. Ejecutar inicio M y observar la ventana «ChuspaDB» y el árbol.
  3. Comprobar `test -d "$HOME_PRUEBA/.chuspadb"`.
  4. Cerrar la aplicación; listar el directorio y conservar evidencia.
- **Resultado esperado verificable:** directorio `.chuspadb` creado bajo el home
  aislado y árbol sin conexiones. No exigir que exista `conexiones.json` antes
  del primer guardado. No se crea configuración portable.

### DB-CFG-02 — JAR sin flag y directorio de trabajo diferente

- **Tipo:** Válido.
- **Escenario:** un JAR no activa por sí solo el modo portable.
- **Datos de entrada concretos:** `$JAR_DIR/ChuspaDB.jar`, flag ausente,
  inicio J desde `$LAB/otro-directorio`; JSON estándar con contenido `[]`.
- **Pasos de ejecución:**
  1. Con la app cerrada, asegurar que no existe `$JAR_DIR/portable.flag`.
  2. Escribir `[]` en `$HOME_PRUEBA/.chuspadb/conexiones.json`; comprobar que
     `$JAR_DIR/.chuspadb` y `$LAB/otro-directorio/.chuspadb` no existen.
  3. Cambiar temporalmente a `$LAB/otro-directorio` y ejecutar inicio J.
  4. Observar el árbol, cerrar y volver a la raíz del clon.
- **Resultado esperado verificable:** lista vacía, archivo leído desde el home;
  no se crean los dos directorios de configuración situados junto al JAR o
  en el directorio de trabajo. La ruta no depende del directorio de trabajo.

### DB-CFG-03 — Flag junto al JAR activa modo portable

- **Tipo:** Válido.
- **Escenario:** activar portable con el indicador en la ubicación correcta.
- **Datos de entrada concretos:** archivo vacío `$JAR_DIR/portable.flag`,
  configuración portable inicialmente ausente y estándar con `[]`; inicio J
  desde `$LAB/otro-directorio`.
- **Pasos de ejecución:**
  1. Con la app cerrada, ejecutar `touch "$JAR_DIR/portable.flag"`.
  2. Registrar hash del JSON estándar y confirmar ausencia de configuración portable.
  3. Ejecutar inicio J desde el directorio de trabajo diferente.
  4. Comprobar `test -d "$JAR_DIR/.chuspadb"`; observar el árbol y cerrar.
  5. Comparar el hash del JSON estándar y comprobar que no existe
     `$LAB/otro-directorio/.chuspadb`.
- **Resultado esperado verificable:** configuración creada junto al JAR, árbol
  vacío y JSON estándar intacto. No exigir `conexiones.json` portable antes de
  guardar. Los logs pueden seguir en el home conforme a `logback.xml`.

### DB-CFG-04 — Flag ignorado al ejecutar desde clases

- **Tipo:** Borde.
- **Escenario:** `mvn javafx:run` no es una ejecución desde JAR.
- **Datos de entrada concretos:** `target/classes/portable.flag` vacío,
  `$JAR_DIR/portable.flag` existente; JSON estándar `[]`; inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, ejecutar `touch target/classes/portable.flag`.
  2. Registrar los archivos existentes en `$JAR_DIR/.chuspadb` y su contenido.
  3. Ejecutar inicio M y observar el árbol; cerrar.
  4. Comprobar que se utilizó el home estándar y que el contenido portable no cambió.
  5. Retirar únicamente `target/classes/portable.flag`, creado para este caso.
- **Resultado esperado verificable:** arranque estándar; el flag no activa
  portable desde clases ni modifica la configuración junto al JAR.

### DB-CFG-05 — Lectura con conexiones.json ausente

- **Tipo:** Borde.
- **Escenario:** directorio existente, archivo de conexiones inexistente.
- **Datos de entrada concretos:** `$HOME_PRUEBA/.chuspadb` existente,
  `conexiones.json` ausente; inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, mover el JSON estándar a `$LAB/respaldo-cfg05.json`.
  2. Verificar `test ! -e "$HOME_PRUEBA/.chuspadb/conexiones.json"`.
  3. Ejecutar inicio M, observar el árbol y cerrar sin guardar.
  4. Comprobar la ausencia del JSON y conservar captura del árbol.
- **Resultado esperado verificable:** `listar()` equivale a lista vacía; no hay
  error de lectura y no se crea el JSON solo por consultarlo.

### DB-CFG-06 — Lista JSON vacía válida

- **Tipo:** Válido.
- **Escenario:** archivo válido sin conexiones.
- **Datos de entrada concretos:** contenido exacto `[]` en el JSON estándar;
  inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, escribir `[]` en el JSON estándar.
  2. Registrar contenido y hash; ejecutar inicio M.
  3. Observar el árbol y cerrar sin guardar.
  4. Comparar contenido y hash del archivo.
- **Resultado esperado verificable:** árbol vacío y archivo intacto; ningún
  error de persistencia ni conexiones de ejemplo añadidas automáticamente.

### DB-CFG-07 — JSON corrupto y protección frente a sobrescritura

- **Tipo:** Inválido.
- **Escenario:** error de lectura durante el arranque.
- **Datos de entrada concretos:** contenido exacto `{"conexiones": [` en el JSON
  estándar; inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, escribir el payload corrupto en el JSON estándar.
  2. Registrar hash y contenido antes del arranque.
  3. Ejecutar inicio M; conservar salida completa y causa de la excepción.
  4. Cerrar cualquier ventana/proceso restante y comparar hash y contenido.
  5. Restaurar el archivo a `[]` para los siguientes casos.
- **Resultado esperado verificable:** la cadena de causas contiene
  `ErrorPersistencia` y `Error al leer conexiones`. En la implementación revisada
  `App.start()` no captura ese error en la carga inicial: el arranque no se
  completa normalmente. El archivo no se borra, repara ni reemplaza con `[]`.
  No exigir un diálogo de recuperación inexistente ni calificar esta excepción
  documentada como fallo por sí sola.

### DB-CFG-08 — Archivo existente de cero bytes

- **Tipo:** Inválido.
- **Escenario:** distinguir un archivo vacío de un archivo ausente.
- **Datos de entrada concretos:** JSON estándar de longitud `0` bytes; inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, ejecutar
     `: > "$HOME_PRUEBA/.chuspadb/conexiones.json"`.
  2. Confirmar que el archivo existe y mide cero bytes.
  3. Ejecutar inicio M, conservar la salida y cerrar cualquier proceso restante.
  4. Comprobar que continúa midiendo cero bytes; restaurarlo a `[]`.
- **Resultado esperado verificable:** error de lectura `ErrorPersistencia` /
  `Error al leer conexiones`, sin arranque normal ni sobrescritura. No tratarlo
  como el caso de archivo ausente.

### DB-CFG-09 — JSON literal null

- **Tipo:** Borde.
- **Escenario:** el repositorio admite resultado deserializado nulo.
- **Datos de entrada concretos:** contenido exacto `null` en el JSON estándar;
  inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, escribir `null` en el JSON estándar y registrar su hash.
  2. Ejecutar inicio M y observar el árbol.
  3. Cerrar sin guardar y comparar el hash del archivo.
- **Resultado esperado verificable:** árbol vacío, arranque normal y archivo
  intacto: el repositorio convierte el resultado nulo en una lista vacía.

### DB-CFG-10 — Guardado por interfaz y conservación tras reinicio

- **Tipo:** Válido.
- **Escenario:** persistir una conexión real desde la interfaz estándar.
- **Datos de entrada concretos:** JSON estándar `[]`; Nombre `CFG_GUARDADA_SQLITE`,
  Motor `SQLITE`, Base de datos `$LAB/datos/cfg-prueba.db` (ruta absoluta real);
  Host, Puerto, Usuario y Password vacíos; inicio M.
- **Pasos de ejecución:**
  1. Con la app cerrada, escribir `[]` en el JSON estándar y ejecutar inicio M.
  2. Abrir Archivo > Nueva conexión… e introducir los valores indicados.
  3. Pulsar Guardar; comprobar que aparece `CFG_GUARDADA_SQLITE` en el árbol.
  4. Cerrar y validar el JSON: exactamente una conexión, `id` no vacío,
     nombre y ruta indicados, `tipoMotor: "SQLITE"`, `puerto: null`,
     `usarSSL: false` y `etiquetas: []`. Registrar el contenido y hash.
  5. Ejecutar de nuevo inicio M; comprobar el mismo nombre en el árbol.
  6. Cerrar sin guardar y comparar JSON y hash: mismos datos e ID.
- **Resultado esperado verificable:** guardado persistente, una sola conexión
  y ningún duplicado ni cambio de opciones tras el reinicio. Si el diálogo no
  abre o falla antes de guardar, registrar ese fallo con evidencia; la parte de
  reinicio queda **Bloqueado**, no **Pasa**. No sustituir este flujo por JSON manual.

### DB-CFG-11 — Conservación de opciones precargadas e independencia de modos

- **Tipo:** Válido.
- **Escenario:** portable carga sus propios datos y conserva opciones de conexión.
- **Datos de entrada concretos:** `$JAR_DIR/portable.flag` existente; payload de
  `conexion-valida.json` en el JSON portable; JSON estándar con `[]`;
  nombre `CFG_REINICIO_SQLITE`, `usarSSL: false`, etiquetas `cfg-1563`, `manual`.
- **Pasos de ejecución:**
  1. Con la app cerrada, escribir `[]` en el JSON estándar y copiar
     `$LAB/conexion-valida.json` a `$JAR_DIR/.chuspadb/conexiones.json`.
  2. Registrar hashes de ambos archivos; ejecutar inicio J.
  3. Comprobar `CFG_REINICIO_SQLITE` en el árbol, cerrar y repetir inicio J.
  4. Comprobar de nuevo la conexión; cerrar y validar JSON y hashes: mismos
     ID, nombre, ruta, motor, `usarSSL` y etiquetas; estándar sigue con `[]`.
  5. Mover el flag a `$LAB/portable.flag-respaldo` e iniciar J sin flag.
  6. Comprobar árbol vacío, cerrar y restaurar el flag junto al JAR.
- **Resultado esperado verificable:** dos reinicios portable conservan los
  datos y opciones sin alterar archivos; quitar el flag selecciona el home
  estándar, sin mezclar ni migrar conexiones. Las etiquetas se comprueban en
  JSON, no en un control de interfaz que el FXML revisado no ofrece. Este caso
  valida lectura/conservación, no reemplaza la prueba de guardado DB-CFG-10.

### DB-CFG-12 — Ruta de configuración ocupada por un archivo

- **Tipo:** Inválido.
- **Escenario:** el destino `.chuspadb` no es un directorio.
- **Datos de entrada concretos:** home nuevo `$LAB/home-conflicto`; archivo
  `$LAB/home-conflicto/.chuspadb` con contenido exacto `NO_ES_DIRECTORIO`;
  ejecución desde clases sin flag.
- **Pasos de ejecución:**
  1. Con la app cerrada, crear `$LAB/home-conflicto` y dentro el archivo indicado.
  2. Registrar contenido y hash de ese archivo.
  3. Desde la raíz del clon ejecutar:
     `JDK_JAVA_OPTIONS="-Duser.home=$LAB/home-conflicto" mvn javafx:run`.
  4. Conservar la salida y cerrar cualquier proceso restante.
  5. Confirmar que `.chuspadb` sigue siendo archivo, con el mismo contenido/hash.
- **Resultado esperado verificable:** `IllegalStateException` cuya causa/mensaje
  incluye `La ruta de configuracion ya existe y no es un directorio`; no arranque
  normal ni sustitución del archivo por un directorio. Si Maven falla antes de
  ejecutar ChuspaDB, marcar Bloqueado, no atribuir ese fallo a ConfiguracionApp.

## Plantilla de registro de resultados

Copiar al informe `tests/reportes/ejecucion-modo-portable-y-configuracion.md`:

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |
| | | | | |

Completar una fila por cada ID `DB-CFG-01` a `DB-CFG-12`, sin inventar resultados.
El informe debe registrar SO, arquitectura, versiones, fecha, SHA probado,
rutas absolutas efectivas y comandos usados. Adjuntar consola/capturas y
comparaciones de contenido/hash bajo
`tests/manuales/evidencias/modo-portable-y-configuracion/`, con nombres como
`DB-CFG-07-consola.txt` o `DB-CFG-10-reinicio.png`, enlazados desde el informe.

**Pasa:** se observó todo el resultado esperado. **Falla:** el producto se
comportó distinto bajo precondiciones satisfechas. **Bloqueado:** no pudo
completarse por un impedimento anterior; describirlo y enlazar su evidencia.
Abrir un issue de tipo `bug` por cada fallo confirmado, referenciarlo sin usar
palabras clave de cierre; un mismo bug que afecte varios casos se enlaza en
cada fila afectada sin duplicar el issue. Proteger datos personales y no adjuntar
credenciales. No rellenar esta plantilla ni añadir evidencias en el PR de
planificación: son responsabilidad del ejecutor independiente.
