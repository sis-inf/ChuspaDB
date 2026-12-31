# Ejecución de pruebas manuales: ejecución asíncrona, cancelación y barra de estado (#1744)

Plan: `tests/casos/funcionales/ejecucion-asincrona-y-cancelacion.md`

## Entorno

| Dato | Valor |
| --- | --- |
| Fecha | 2026-12-30 |
| SO / arquitectura | Windows 11 (10.0), amd64 |
| JDK | Eclipse Temurin 25.0.5.1 |
| Maven | 3.10.2 |
| SHA probado | `7f0fd5c1d20f636817f3de7e8e085135b8668a24` |
| Arranque | `mvn -B javafx:run` |
| Base de datos | SQLite local `prueba-async.db` (conexión `prueba-async`) |

Detalle: [entorno.txt](../manuales/evidencias/ejecucion-asincrona-y-cancelacion/entorno.txt)
Consola de toda la sesión: [consola-sesion.txt](../manuales/evidencias/ejecucion-asincrona-y-cancelacion/consola-sesion.txt)

## Resultados

| ID | Datos usados | Resultado real | Estado | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- | --- |
| DB-ASYNC-01 | Consulta 3.3 | Terminó a los 6,18 s (cronómetro externo) / 4833 ms (UI), pero el panel mostró 0 filas y «Tabla sin columnas» en lugar de una fila con `total = 30000000` | Falla | [captura][i01] | #1792 |
| DB-ASYNC-02 | Consulta 3.3 | Tiempo correcto: 5,68 s externo / 4839 ms en la barra (diferencia 841 ms, ≤ 1000 ms). La barra mostró 0 filas en lugar de `1 filas` | Falla | [captura][i02] | #1792 |
| DB-ASYNC-03 | Consulta 3.2 | 3 filas, tiempo < 1000 ms, sin spinner visible | Pasa | [captura][i03] | - |
| DB-ASYNC-04 | Consulta 3.3 (spinner activo) | No existe ningún control de cancelación: el menú Archivo solo ofrece «Nueva conexión...» y «Salir» | Bloqueado | [captura][i04] | - |
| DB-ASYNC-05 | Consulta 3.3 (spinner activo) | Botón «Ejecutar» deshabilitado; la pestaña Historial no ofrece cancelar | Bloqueado | [captura][i05] | - |
| DB-ASYNC-06 | Consulta 3.3 (spinner activo) | Sin control de cancelación al cambiar de pestaña o de conexión | Bloqueado | [captura][i06] | - |
| DB-ASYNC-07 | Consulta 3.3 (spinner activo) | Sin flujo de cancelación en la interfaz (menú Archivo con «Salir» resaltado) | Bloqueado | [captura][i07] | - |
| DB-ASYNC-08 | Consulta 3.3, luego 3.2 | Con la primera en curso, el botón estaba deshabilitado y al intentar lanzar 3.2 la barra mostró «Ya una consulta en ejecución en este ejecutor»; no se inició una segunda ejecución. La primera consulta mostró el mismo resultado vacío que en DB-ASYNC-01 | Pasa | [captura][i08] | - |
| DB-ASYNC-09 | Consulta 3.7 | Columnas `id`, `nombre`, «Tabla sin contenido», 0 filas y 4 ms; sin spinner | Pasa | [captura][i09] | - |
| DB-ASYNC-10 | Consulta 3.5 y luego 3.2 | Mensaje de error con `SELEC`, `0 ms`; la consulta 3.2 posterior funcionó | Pasa | [captura][i10] | - |
| DB-ASYNC-11 | Consulta 3.6 | Mensaje `no such table: tabla_que_no_existe`, `0 ms`, sin spinner | Pasa | [captura][i11] | - |
| DB-ASYNC-12 | Editor vacío | No se ejecutó ninguna consulta ni aumentaron las estadísticas (19 queries, 4 fallidas), pero tampoco se mostró aviso ni diálogo; la barra conservó el error y «3 filas» anteriores | Falla | [captura][i12] | #1794 |
| DB-ASYNC-13 | Consulta 3.3 en SQLite; MySQL/PostgreSQL | No hay servidor MySQL/PostgreSQL configurado y no existe control de cancelación | Bloqueado | [captura][i13] | - |
| DB-ASYNC-14 | Consulta 3.2 y luego 3.6 | Tras `3 filas`, el error de 3.6 dejó la etiqueta de filas en `3 filas` junto al mensaje de error | Falla | [captura][i14] | #1793 |

**Resumen:** 14 casos, 5 pasan, 4 fallan, 5 bloqueados.

## Observaciones

- **DB-ASYNC-01, 02 (y 08):** las consultas que empiezan con `WITH` (CTE) no devuelven resultados. `SqlValidator.tipo()` solo reconoce `SELECT`, `INSERT`, `UPDATE`, `DELETE`, `CREATE`, `DROP` y `ALTER`; `WITH` queda como `DESCONOCIDO` y `EjecutorQuery` la envía por `executeUpdate`, así que el conjunto de filas se descarta y el panel muestra 0 filas. La consulta sí se ejecuta completa (tarda ~5 s).
- **Respuesta de la ventana (DB-ASYNC-01):** se repitió la consulta 3.3 con el límite subido a `100000000`, que tardó unos 26-27 s. Durante toda la ejecución se movió y redimensionó la ventana, se hizo scroll y se pasó el cursor sobre los botones de la barra de herramientas: la ventana respondió siempre, sin trabarse y sin «No responde». El caso sigue en Falla por el resultado vacío, no por la respuesta de la interfaz.
- **DB-ASYNC-14:** en `App.mostrarResultadoQuery`, el caso `ERROR` actualiza el mensaje pero no la etiqueta de filas, por eso queda el valor de la consulta anterior.
- **DB-ASYNC-12:** `PanelEditorSQLController` descarta el texto vacío con un `return` silencioso, sin llegar al diálogo «La sentencia SQL está vacía» que sí existe en `App.ejecutarSQL`. Esto no es una excepción ni un error de consola; es falta de aviso.
- **Cancelación (DB-ASYNC-04, 05, 06, 07, 13):** coincide con la brecha de la sección 6 del plan: `cancelarConsultaActiva()` existe pero ningún control de la interfaz la invoca. Estos casos se ejecutaron con la consulta 3.3 en lugar de la 3.4 porque no había cómo cancelar; se registran como Bloqueados, no como fallos.
- Los casos 04 a 07 y 13 no se pudieron comprobar de otra forma; se pueden repetir cuando exista el control de cancelación.

[i01]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-01-ventana.png
[i02]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-02-ventana.png
[i03]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-03-ventana.png
[i04]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-04-ventana.png
[i05]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-05-ventana.png
[i06]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-06-ventana.png
[i07]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-07-ventana.png
[i08]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-08-ventana.png
[i09]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-09-ventana.png
[i10]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-10-ventana.png
[i11]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-11-ventana.png
[i12]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-12-ventana.png
[i13]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-13-ventana.png
[i14]: ../manuales/evidencias/ejecucion-asincrona-y-cancelacion/DB-ASYNC-14-ventana.png
