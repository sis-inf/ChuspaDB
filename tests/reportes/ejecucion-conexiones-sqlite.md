# Ejecución manual de gestión de conexiones SQLite

- Fecha de ejecución — 11 de diciembre de 2026.
- Entorno — Microsoft Windows 11 Pro x64, versión 10.0.26300. JDK Temurin 25.0.5.1, Apache Maven 3.9.12, JavaFX 27.0.1, SQLite JDBC 3.46.0.0 y Python 3.13.15 / SQLite 3.50.4 para preparar los datos.
- Aplicación — ChuspaDB 0.1.0, `sis-inf/ChuspaDB:dev`, SHA `3ebcf8a46940c8ce2f2d1deec6eea9671f228a3f`.
- Plan — [Gestión de conexiones SQLite](../casos/funcionales/conexiones-sqlite.md), ejecutado en un perfil Java independiente. El plan de `dev` se incorporó en `041c8f8add9ff5f987b181615d90f15f87950472`, de `jhas-ct`.

## Preparación

Compilar con `mvn clean compile`. Iniciar con `mvn javafx:run`. Para aislar los archivos de la aplicación en Windows, apuntar `-Duser.home` de la JVM de ejecución a un directorio temporal vacío. El archivo de conexiones se encuentra bajo `.chuspadb/conexiones.json` dentro de ese perfil.

Preparar `tienda.db` con el SQL del plan. Verificar que `clientes`, `productos` y `pedidos` contienen 4, 4 y 5 filas, respectivamente. Copiar `tienda.db` a `carpeta con ñ y espacios/base año.db`. Crear `corrupta.db` como archivo de texto plano con el contenido del plan. Mantener ausentes `nueva.db` y el directorio `no-existe` al iniciar la suite.

## Resumen

De los 15 casos del plan, 2 pasaron, 4 fallaron y 9 quedaron bloqueados. La falta de tablas bajo `main` se reprodujo con tres conexiones. Una conexión apuntada a un archivo de texto se mostró activa y solo advirtió `SQLITE_NOTADB` al ejecutar una consulta sobre su esquema.

La ventana modal se abrió y permitió observar el estado inicial. La herramienta de escritorio no aplicó la entrada de texto ni el cambio de motor en ese diálogo. Para continuar con los escenarios que requerían conexiones guardadas se precargaron entradas de prueba en el JSON aislado.

## Resultados por caso

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-SQLITE-01 | El formulario modal impidió completar el nombre y la ruta con el control de escritorio disponible. La entrada precargada permitió comprobar listados posteriores. En servicio, otra instancia del repositorio recuperó `Tienda QA` tras guardar. | Bloqueado | [Formulario][modal], [servicio][servicio] | — |
| DB-SQLITE-02 | El formulario modal impidió completar los campos y ejecutar el flujo Probar → Cancelar. El DAO probó el archivo existente y el hash del JSON se conservó en la comprobación auxiliar. | Bloqueado | [Formulario][modal], [servicio][servicio] | — |
| DB-SQLITE-03 | El formulario modal impidió introducir la ruta nueva y usar Probar y Guardar. El DAO creó el archivo en un perfil auxiliar, lo abrió y devolvió una lista de tablas vacía. | Bloqueado | [Formulario][modal], [servicio][servicio] | — |
| DB-SQLITE-04 | La conexión `Tienda QA` se precargó en el perfil temporal y se abrió tras reiniciar la aplicación. En el árbol, `main` quedó como hoja sin `clientes`, `productos` ni `pedidos`. El SELECT de la aplicación mostró 4 filas y conservó `José Pérez Núñez` y `Ñusta Condori`. El DAO listó por separado las tres tablas. | Falla | [Conexión][04c], [árbol][04a], [SELECT][04q], [servicio][servicio] | Borrador pendiente de publicación |
| DB-SQLITE-05 | El alta desde el formulario quedó bloqueada. El JSON de `Tienda QA` del perfil de interfaz fue precargado para los demás casos. El JSON escrito por el repositorio en el perfil auxiliar tenía motor `SQLITE`, ruta exacta, UUID válido, puerto nulo y SSL falso. | Bloqueado | [Precondición][fixture], [servicio][servicio] | — |
| DB-SQLITE-06 | El formulario modal impidió guardar las dos conexiones. El JSON precargado mostró dos entradas `Duplicada` en el árbol y la comprobación auxiliar de guardado generó dos IDs distintos. | Bloqueado | [Árbol][04c], [precondición][fixture], [servicio][servicio] | — |
| DB-SQLITE-07 | Se abrió en la aplicación la conexión `Ruta especial` precargada con `carpeta con ñ y espacios/base año.db`. La barra indicó conexión activa y `main` quedó sin tablas. El DAO listó las tres tablas y el repositorio recuperó la ruta exactamente. Probar y Guardar desde el diálogo quedaron bloqueados. | Falla | [Árbol][07a], [servicio][servicio] | Mismo borrador de DB-SQLITE-04 |
| DB-SQLITE-08 | Se revisaron Archivo y el menú contextual, luego se editó el nombre en el JSON aislado. Tras reiniciar, apareció `Tienda QA editada` y abrió la conexión, pero `main` quedó sin las tablas esperadas. | Falla | [Archivo][08m], [contextual][08c], [edición][08e], [árbol][08a], [servicio][servicio] | Mismo borrador de DB-SQLITE-04 |
| DB-SQLITE-09 | Clic derecho, Supr y el botón `−` no eliminaron ninguna entrada en la interfaz. Se eliminó una de las dos entradas `Duplicada` del JSON temporal con la aplicación cerrada. Después de reiniciar apareció una sola entrada y el SHA-256 de `tienda.db` coincidió con el inicial. | Pasa | [Contextual][09c], [controles][09s], [JSON y base][09j], [reinicio][09r] | — |
| DB-SQLITE-10 | Probar y Guardar con el formulario completamente vacío mostraron `El nombre de la conexión es obligatorio`. La ruta válida exigida por el caso no pudo introducirse con el control del diálogo. | Bloqueado | [Probar][10p], [guardar][10g], [formulario][modal] | — |
| DB-SQLITE-11 | El formulario modal impidió introducir `Sin archivo` y comprobar los mensajes de Probar y Guardar con la ruta vacía. | Bloqueado | [Formulario][modal] | — |
| DB-SQLITE-12 | El formulario modal impidió introducir la ruta inexistente y pulsar Probar con los datos del plan. El DAO rechazó el archivo y el intento no creó la carpeta. | Bloqueado | [Formulario][modal], [servicio][servicio] | — |
| DB-SQLITE-13 | La conexión `Corrupta` precargada quedó activa sin advertencia al abrirse y `main` apareció sin tablas. La interfaz mostró `SQLITE_NOTADB` al ejecutar `SELECT name FROM sqlite_master;`. El texto y SHA-256 del archivo coincidieron con el original. Los pasos Probar y Guardar del diálogo quedaron bloqueados. | Falla | [Conexión][13a], [error][13e], [contenido][13h], [servicio][servicio] | Borrador independiente pendiente de publicación |
| DB-SQLITE-14 | Con el JSON malformado, `mvn javafx:run` terminó con código 1 y `Error al leer conexiones`. El archivo inválido conservó sus bytes. Con ChuspaDB cerrada se restauró el respaldo y su SHA-256 coincidió con la copia original. Con el archivo restaurado, la aplicación inició nuevamente. La prueba define el fallo de arranque como un comportamiento que puede observarse y exige preservar el archivo. | Pasa | [Arranque y restauración][14a], [servicio][servicio] | — |
| DB-SQLITE-15 | El formulario mostró SQLite por defecto, con Host, Puerto, Usuario, Password y SSL deshabilitados. El desplegable mostró MySQL, pero el control de escritorio no aplicó la selección en la ventana modal. Quedó pendiente comprobar la habilitación con MySQL y el retorno a SQLite. | Bloqueado | [Formulario][modal], [motores][15m], [selección][15s] | — |

## Reanudación de los casos bloqueados

Con teclado y ratón físicos, abrir **Archivo → Nueva conexión** desde un perfil limpio y repetir DB-SQLITE-01 a 03, 05, 06, 10 a 12 y 15 con los datos del plan. Completar también Probar y Guardar en DB-SQLITE-07 y 13. Capturar los mensajes de cada acción y comprobar el JSON antes y después. Los dos defectos confirmados quedan en borradores locales para revisión y publicación.

## Evidencias y criterio de resultado

Las observaciones de JShell se hicieron sobre las clases empaquetadas de `dev`, con copias de los archivos de prueba y otro perfil. Sirven para verificar DAO, JDBC y el repositorio de JSON. Los estados del plan dependen de los recorridos manuales de la interfaz y sus comprobaciones asociadas. El [registro de ejecución del diálogo][bloqueo] reúne las observaciones de control del escritorio. La [salida de compilación y comprobaciones][herramientas] documenta los comandos y resultados de la base probada.

[Servicio]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-servicio-complementario.txt
[04c]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-04-conexion-precargada.jpg
[04a]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-04-main-sin-tablas.jpg
[04q]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-04-select-clientes.jpg
[07a]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-07-ruta-especial-sin-tablas.jpg
[08m]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-08-menu-archivo.jpg
[08c]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-08-sin-menu-contextual.jpg
[08e]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-08-edicion-json.txt
[08a]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-08-editada-sin-tablas.jpg
[fixture]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-precondicion-conexiones.txt
[09c]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-09-sin-menu-contextual.jpg
[09s]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-09-suprimir-y-menos-sin-cambio.jpg
[09j]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-09-json-y-base.txt
[09r]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-09-una-duplicada-tras-reinicio.jpg
[13a]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-13-corrupta-activa-sin-aviso.jpg
[13e]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-13-error-al-consultar.jpg
[13h]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-13-contenido-y-hash.txt
[14a]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-14-arranque-y-restauracion.txt
[modal]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-15-sqlite-inicial.jpg
[15m]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-15-lista-de-motores.jpg
[15s]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-15-seleccion-no-aplicada.jpg
[10p]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-10-parcial-probar.jpg
[10g]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-10-parcial-guardar.jpg
[bloqueo]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-precondicion-dialogo.txt
[herramientas]: ../manuales/evidencias/conexiones-sqlite/DB-SQLITE-comprobaciones-dev.txt
