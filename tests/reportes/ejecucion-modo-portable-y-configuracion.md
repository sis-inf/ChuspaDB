# Ejecución de pruebas manuales: modo portable y configuración (#1698)

Plan: `tests/casos/funcionales/modo-portable-y-configuracion.md`

## Entorno

| Dato | Valor |
| --- | --- |
| Fecha | 2026-12-26 |
| SO / arquitectura | Ubuntu 24.04.3 LTS en WSL2 (Linux 6.6.87.2), x86_64 |
| JDK | OpenJDK 25.0.5.1 |
| Maven | 3.8.7 |
| SHA probado | `1a3afa024f4600bfe0ba08612b56e2df2fa7e83c` |
| Laboratorio (`LAB`) | `/tmp/chuspadb-cfg-30pMJK` |

Detalle: [entorno.txt](../manuales/evidencias/modo-portable-y-configuracion/entorno.txt)

## Comandos usados

- Compilación: `mvn -B -DskipTests clean package`
- Inicio M: `JDK_JAVA_OPTIONS="-Duser.home=$LAB/home" mvn -B javafx:run`
- Inicio J: `java "-Duser.home=$LAB/home" -jar "$LAB/portable/ChuspaDB.jar"`
- DB-CFG-12 usa `$LAB/home-conflicto` como `user.home`.

## Resultados

| ID | Datos usados | Resultado real | Estado | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- | --- |
| DB-CFG-01 | Home sin `.chuspadb`, inicio M | Se creó `.chuspadb` vacío; árbol sin conexiones | Pasa | [consola][c01], [captura][i01] | - |
| DB-CFG-02 | Sin flag, JSON `[]`, inicio J | Árbol vacío; no se creó configuración junto al JAR ni en el directorio de trabajo | Pasa | [consola][c02], [captura][i02] | - |
| DB-CFG-03 | `portable.flag` junto al JAR | Se creó `portable/.chuspadb`; JSON estándar intacto | Pasa | [consola][c03], [captura][i03] | - |
| DB-CFG-04 | Flag en `target/classes`, inicio M | Árbol vacío; configuración portable sin cambios | Pasa | [consola][c04], [captura][i04] | - |
| DB-CFG-05 | `conexiones.json` ausente | Árbol vacío sin error; el JSON no se creó | Pasa | [consola][c05], [captura][i05] | - |
| DB-CFG-06 | JSON `[]` | Árbol vacío; hash sin cambios | Pasa | [consola][c06], [captura][i06] | - |
| DB-CFG-07 | JSON `{"conexiones": [` | `ErrorPersistencia: Error al leer conexiones`, salida 1; archivo intacto | Pasa | [consola][c07] | - |
| DB-CFG-08 | JSON de 0 bytes | `ErrorPersistencia: Error al leer conexiones`, salida 1; sigue en 0 bytes | Pasa | [consola][c08] | - |
| DB-CFG-09 | JSON `null` | Árbol vacío; hash sin cambios | Pasa | [consola][c09], [captura][i09] | - |
| DB-CFG-10 | `CFG_GUARDADA_SQLITE`, SQLite, sin SSL | Guardada y visible tras reiniciar; mismo ID y hash | Pasa | [consola][c10], [guardado][i10a], [reinicio][i10b] | - |
| DB-CFG-11 | Portable con `CFG_REINICIO_SQLITE`, estándar `[]` | Visible con flag en dos arranques; árbol vacío sin flag; hashes sin cambios | Pasa | [consola][c11], [con flag][i11a], [sin flag][i11b] | - |
| DB-CFG-12 | `.chuspadb` es un archivo con `NO_ES_DIRECTORIO` | `IllegalStateException`, salida 1; archivo intacto | Pasa | [consola][c12] | - |

**Resumen:** 12 ejecutados, 12 pasan, 0 fallan, 0 bloqueados.

## Observaciones

- Se usó JDK 25 porque el proyecto depende de JavaFX 27.0.1.
- Los casos 02 a 06 y 09 se repitieron para tomar sus capturas; la consola adjunta es la de la repetición.
- La consola muestra la advertencia `No se encontró la hoja de estilos /css/chuspadb.css`. No afectó el resultado de los casos.
- La copia de trabajo tenía 6 archivos con diferencias solo de fin de línea (`git diff --ignore-space-at-eol` vacío). No forman parte de este PR.
- Las capturas de DB-CFG-02, 03, 04, 05, 09 y 11 (sin flag) son idénticas byte a byte porque la ventana muestra el mismo estado (árbol vacío). Se tomaron por separado: en Windows son archivos distintos, con horas 21:07:41, 21:22:36, 21:24:01, 21:25:51, 21:27:04 y 21:29:57 (2026-12-26).

[c01]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-01-consola.txt
[c02]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-02-consola.txt
[c03]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-03-consola.txt
[c04]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-04-consola.txt
[c05]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-05-consola.txt
[c06]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-06-consola.txt
[c07]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-07-consola.txt
[c08]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-08-consola.txt
[c09]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-09-consola.txt
[c10]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-10-consola.txt
[c11]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-11-consola.txt
[c12]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-12-consola.txt
[i01]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-01-ventana.png
[i02]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-02-ventana.png
[i03]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-03-ventana.png
[i04]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-04-ventana.png
[i05]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-05-ventana.png
[i06]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-06-ventana.png
[i09]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-09-ventana.png
[i10a]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-10-guardado.png
[i10b]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-10-reinicio.png
[i11a]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-11-con-flag.png
[i11b]: ../manuales/evidencias/modo-portable-y-configuracion/DB-CFG-11-sin-flag.png
