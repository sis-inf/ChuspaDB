# Ejecución del checklist multi-motor (#1740)

## Entorno

| Dato | Valor |
| --- | --- |
| Sistema operativo | Ubuntu 24.04.3 LTS (WSL2, kernel 6.6.87.2) |
| JDK | OpenJDK 25.0.5.1 |
| Maven | 3.8.7 |
| SQLite | 3.45.1 |
| MySQL | 8.0.46 |
| PostgreSQL | 16.16 |
| Commit probado | 1a3afa024f4600bfe0ba08612b56e2df2fa7e83c |

Evidencias en `tests/manuales/evidencias/checklist-multi-motor/`.

## Resumen

17 casos: 10 Pasa, 3 Falla, 4 Bloqueado.

## Resultados

| ID | Resultado real (SQLite, MySQL, PostgreSQL) | Estado | Evidencia | Bug |
| --- | --- | --- | --- | --- |
| DB-CHK-MOT-01 | Los tres conectan y devuelven 1 | Pasa | DB-CHK-MOT-01-* | |
| DB-CHK-MOT-02 | SQLite y MySQL muestran error; PostgreSQL conecta pese al puerto 5999 | Falla | DB-CHK-MOT-02-* | #1787 |
| DB-CHK-MOT-03 | Los tres conectan sin mostrar tablas y devuelven 1 | Pasa | DB-CHK-MOT-03-* | |
| DB-CHK-MOT-04 | En los tres no aparecen las tablas en el explorador | Falla | DB-CHK-MOT-04-* | #1788 |
| DB-CHK-MOT-05 | No se puede seleccionar una tabla | Bloqueado | DB-CHK-MOT-04-* | #1788 |
| DB-CHK-MOT-06 | No se puede seleccionar una tabla | Bloqueado | DB-CHK-MOT-04-* | #1788 |
| DB-CHK-MOT-07 | Los tres devuelven las 3 filas con acentos correctos | Pasa | DB-CHK-MOT-07-* | |
| DB-CHK-MOT-08 | Los tres muestran columnas y 0 filas | Pasa | DB-CHK-MOT-08-* | |
| DB-CHK-MOT-09 | Los tres muestran error y luego devuelven 3 | Pasa | DB-CHK-MOT-09* | |
| DB-CHK-MOT-10 | INSERT, UPDATE y DELETE correctos en los tres | Pasa | DB-CHK-MOT-10* | |
| DB-CHK-MOT-11 | La confirmación del DELETE no tiene Cancelar; al cerrarla se conservan 3 filas | Falla | DB-CHK-MOT-11* | #1789 |
| DB-CHK-MOT-12 | Los tres rechazan ambos INSERT y conservan 3 filas | Pasa | DB-CHK-MOT-12* | |
| DB-CHK-MOT-13 | No se puede seleccionar la tabla para generar el script | Bloqueado | DB-CHK-MOT-04-* | #1788 |
| DB-CHK-MOT-14 | No se puede seleccionar la tabla para generar el script | Bloqueado | DB-CHK-MOT-04-* | #1788 |
| DB-CHK-MOT-15 | CSV correcto en los tres (SQLite escribe 150.5 y 0.0) | Pasa | DB-CHK-MOT-15-* | |
| DB-CHK-MOT-16 | JSON y Excel con María Ñandú en los tres | Pasa | DB-CHK-MOT-16-* | |
| DB-CHK-MOT-17 | Botón desactivado y 1 filas afectadas en los tres | Pasa | DB-CHK-MOT-17-* | |

## Observaciones

- La barra de estado conserva el mensaje de error después de un SELECT correcto, y muestra "1 filas" cuando el INSERT falla.
- El menú de exportación cambia de posición: con el botón visible se abre en la esquina superior izquierda; desde `>>`, a un costado.
- El explorador muestra `Conexion{id=...}` en lugar del nombre de la conexión.
