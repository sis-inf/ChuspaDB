# Informe de pruebas manuales — smoke de ChuspaDB

- **Fecha** 2026-12-11
- **Issue** [#1707](https://github.com/sis-inf/ChuspaDB/issues/1707)
- **Plan** [`smoke-suite.md`](../casos/regresion/smoke-suite.md), integrado en `dev`
- **Rama** `test/ejecucion-smoke-suite-chuspadb`
- **SHA de `dev` probado** `3ebcf8a46940c8ce2f2d1deec6eea9671f228a3f`
- **Entorno** Windows 11 Pro x64, compilación 26300, Temurin OpenJDK 25.0.5.1+2, Apache Maven 3.9.12 y JavaFX 27.0.1

## Resumen ejecutivo

La aplicación se compiló, abrió y ejecutó consultas contra una base SQLite temporal. Exportar y cancelar la exportación funcionaron. Se confirmaron dos fallos: el editor vacío no mostró la alerta prevista y el nodo `main` no mostró la tabla `clientes`. La pérdida de foco en la herramienta de escritorio bloqueó los tres casos del diálogo de conexión. Los dos hallazgos siguen pendientes de publicación como issues de tipo bug.

## Entorno y adaptación del plan

Se usó un perfil Java de QA aislado mediante `-Duser.home` y rutas temporales de Windows para `smoke.db` y los CSV. `smoke.db` contiene `clientes(id, nombre)` con las filas `(1, Ana)` y `(2, Luis)` del plan. Para DB-SMK-06 y los casos posteriores que requerían conexión, se precargó `smoke-sqlite` en el perfil aislado tras el bloqueo de DB-SMK-03. La aplicación probada corresponde al SHA registrado. La prueba técnica con un título añadido al diálogo, realizada en una copia de trabajo, tampoco resolvió el foco y quedó fuera de la ejecución contabilizada. [Adaptación de diagnóstico](../manuales/evidencias/smoke-suite/evidencia-adaptacion-modal.txt)

## Métricas

| Planificados | Ejecutados con resultado | Pasa | Falla | Bloqueado |
| ---: | ---: | ---: | ---: | ---: |
| 13 | 10 | 8 | 2 | 3 |

## Resultados por caso

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |
| DB-SMK-01 | `mvn clean compile` compiló 51 fuentes y terminó en `BUILD SUCCESS` tras usar el almacén de certificados de Windows para descargar dependencias. | Pasa | [Salida de compilación y comprobaciones](../manuales/evidencias/smoke-suite/evidencia-comprobaciones-dev.txt) | — |
| DB-SMK-02 | `mvn javafx:run` abrió ChuspaDB con `Archivo`, `Sesión`, `Ayuda` y estado `Sin conexión`. El arranque registró una advertencia de CSS, sin excepción de inicio. La primera sesión cerró con código Maven 0. | Pasa | [Ventana inicial](../manuales/evidencias/smoke-suite/DB-SMK-02-ventana-inicial.jpg) · [Arranque y cierre](../manuales/evidencias/smoke-suite/DB-SMK-02-arranque-y-cierre.txt) | — |
| DB-SMK-03 | Se abrió el diálogo de nueva conexión. La herramienta de escritorio perdió el foco al intentar escribir en el modal; el ciclo de Probar, Guardar y verificar el JSON quedó pendiente. | Bloqueado | [Diálogo en `dev`](../manuales/evidencias/smoke-suite/DB-SMK-03-formulario-sin-titulo.jpg) · [Registro del bloqueo](../manuales/evidencias/smoke-suite/DB-SMK-03-05-bloqueo-modal.txt) | — |
| DB-SMK-04 | La pérdida de foco impidió ingresar `smoke-sin-archivo` en el diálogo y probar la validación de ruta vacía. | Bloqueado | [Registro del bloqueo](../manuales/evidencias/smoke-suite/DB-SMK-03-05-bloqueo-modal.txt) | — |
| DB-SMK-05 | La pérdida de foco impidió ingresar `smoke-ruta-mala` y la ruta inexistente para probar la respuesta. | Bloqueado | [Registro del bloqueo](../manuales/evidencias/smoke-suite/DB-SMK-03-05-bloqueo-modal.txt) | — |
| DB-SMK-06 | El doble clic en la entrada precargada abrió la conexión y mostró `main` y `smoke-sqlite` como conexión activa. | Pasa | [Árbol y conexión activa](../manuales/evidencias/smoke-suite/DB-SMK-06-esquema-y-conexion.jpg) · [Precondición](../manuales/evidencias/smoke-suite/fixture-de-conexion.txt) | — |
| DB-SMK-07 | Ejecutar `SELECT 1` dejó una columna `1` con valor `1`. `Ctrl+Enter` con `SELECT id, nombre FROM clientes ORDER BY id` devolvió `1, Ana` y `2, Luis`; la exportación quedó habilitada. | Pasa | [SELECT 1](../manuales/evidencias/smoke-suite/DB-SMK-07-select-1.jpg) · [Ctrl+Enter](../manuales/evidencias/smoke-suite/DB-SMK-07-clientes-ctrl-enter.jpg) | — |
| DB-SMK-08 | Se pulsó `Limpiar` y después `Ejecutar` con la conexión activa. El editor quedó vacío y la aplicación conservó los resultados anteriores. La alerta `Consulta inválida` no apareció. | Falla | [Editor vacío tras ejecutar](../manuales/evidencias/smoke-suite/DB-SMK-08-editor-vacio-sin-alerta.jpg) | Borrador DB-SMK-08, publicación pendiente |
| DB-SMK-09 | Después de reiniciar y sin activar ninguna conexión, Ejecutar `SELECT 1` mostró `Sin conexión`, `No existe conexión activa` y `Abra una conexión primero`. | Pasa | [Alerta sin conexión](../manuales/evidencias/smoke-suite/DB-SMK-09-sin-conexion.jpg) | — |
| DB-SMK-10 | Se reabrió `smoke-sqlite` y se ejecutó `SELECT * FROM tabla_inexistente`. El panel informó un error, la barra de estado mostró `no such table: tabla_inexistente` y `Exportar CSV...` quedó deshabilitado. La aplicación siguió abierta. | Pasa | [Error de SQLite](../manuales/evidencias/smoke-suite/DB-SMK-10-error-sql.jpg) · [Exportación deshabilitada](../manuales/evidencias/smoke-suite/DB-SMK-10-csv-deshabilitado.jpg) | — |
| DB-SMK-11 | Se ensanchó el panel para acceder al botón de exportación y se guardó `smoke-clientes.csv`. Sin alerta de exportación. El CSV contiene exactamente `id,nombre`, `1,Ana` y `2,Luis`. | Pasa | [Después de guardar](../manuales/evidencias/smoke-suite/DB-SMK-11-despues-de-guardar.jpg) · [Verificación del CSV](../manuales/evidencias/smoke-suite/DB-SMK-11-12-verificacion-csv.txt) | — |
| DB-SMK-12 | Se indicó el nombre `smoke-cancelado.csv` y se pulsó `Cancelar`. Se cerró el diálogo sin alerta y PowerShell devolvió `False` al comprobar el archivo. | Pasa | [Después de cancelar](../manuales/evidencias/smoke-suite/DB-SMK-12-despues-de-cancelar.jpg) · [Verificación del archivo](../manuales/evidencias/smoke-suite/DB-SMK-11-12-verificacion-csv.txt) | — |
| DB-SMK-13 | El doble clic sobre `main` dejó el nodo sin hijos. `clientes` se puede consultar y devolvió las dos filas en la misma sesión. | Falla | [Esquema sin tablas](../manuales/evidencias/smoke-suite/DB-SMK-13-main-sin-tablas.jpg) | Borrador común de tablas SQLite en el árbol, publicación pendiente |

## Observaciones de cierre

Después de una consulta exitosa, la barra de estado conservó el texto del error SQL anterior. La exportación se completó. Al terminar DB-SMK-13 se cerró la ventana con el botón X y Maven terminó con código 0. [Salida de cierre](../manuales/evidencias/smoke-suite/DB-SMK-cierre-final.txt)

## Comprobaciones del proyecto sobre el mismo SHA

La compilación, el empaquetado sin ejecutar tests, la validación de estructura y Checkstyle terminaron con éxito. Maven ejecutó 767 tests y reportó 0 fallos, 1 error y 0 omitidos. El error fue `InvalidPath` al probar `:memory:` en Windows. También se registró un error de instrumentación de JaCoCo con clases de Java 25. El reporte de JaCoCo pudo generarse, con 48,04 % de cobertura de instrucciones y 46,18 % de líneas; la comprobación del umbral del 60 % falló. El verificador de paquetes Java reportó 79 discrepancias en 84 archivos inspeccionados. [Extracto reproducible de terminal](../manuales/evidencias/smoke-suite/evidencia-comprobaciones-dev.txt)

## Criterios pendientes

Repetir DB-SMK-03 a DB-SMK-05 con acceso directo al diálogo y enlazar los issues de tipo bug de DB-SMK-08 y DB-SMK-13 cuando se publiquen.

## Reproducción

1. Trabaja sobre `dev` actualizado y registra el SHA con `git rev-parse HEAD`. Prepara el perfil y la base de pruebas según el plan. En Windows, usa rutas de una carpeta temporal y conserva los dos registros de `clientes`.
2. Ejecuta `mvn clean compile` y `mvn javafx:run`. Con el control directo del escritorio, completa DB-SMK-03 a DB-SMK-05 según el plan y comprueba el archivo de conexiones del perfil QA.
3. Continúa en orden por DB-SMK-13 y reinicia en DB-SMK-09. Conserva capturas y los archivos de salida de cada caso. Enlaza el issue de tipo `bug` correspondiente a cada fallo confirmado en la tabla.
