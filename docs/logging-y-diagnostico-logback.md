# Logging y diagnóstico con Logback

ChuspaDB usa SLF4J como API y Logback como implementación. La configuración está en `src/main/resources/logback.xml` y se empaqueta dentro del `.jar`.

## 1. Valores por defecto

| Elemento | Valor |
| --- | --- |
| Nivel raíz | `INFO` |
| Paquete `edu.sisinf.chuspadb` | `INFO` |
| Librerías ruidosas (`com.mysql`, `org.fxmisc`, `javafx`) | `WARN` |
| Consola | solo `WARN` o superior |
| Archivo | `chuspadb.log` con todo desde `INFO` |
| Formato de fecha | ISO-8601 con zona horaria |

Ejemplo de línea:

```
2026-11-29T18:48:08.926-04:00 INFO  [main] edu.sisinf.chuspadb.Prueba - mensaje
```

## 2. Rotación

El archivo activo es `chuspadb.log`. Se rota por día y por tamaño con `SizeAndTimeBasedRollingPolicy`:

- Tamaño máximo por archivo: 10 MB (`maxFileSize`).
- Historial: 14 días (`maxHistory`).
- Tope total en disco: 100 MB (`totalSizeCap`).
- Archivos rotados: `chuspadb.AAAA-MM-DD.N.log`, donde `N` es el número de fragmento del día.

Al superar el tope total, Logback elimina primero los archivos más antiguos.

### Mensajes que no pasan por Logback

Algunas clases (`ConnectionProvider`, `QueryTimer`, `QueryResult`, `ExploradorEsquemas`, `ExportadorExcel`) usan `java.util.logging` en lugar de SLF4J. A menos que se configure un puente hacia SLF4J, sus mensajes no siguen los niveles de `logback.xml` ni se guardan en `chuspadb.log`; salen por la consola. Al recolectar evidencia, captura también la salida de la terminal (sección 8).

## 3. Ubicación de los archivos

| Modo | Directorio de logs |
| --- | --- |
| Normal (Linux/macOS) | `~/.ChuspaDB/logs/` |
| Normal (Windows) | `C:\Users\<usuario>\.ChuspaDB\logs\` |
| Portable (`portable.flag` junto al `.jar`) | igual que el modo normal: `~/.ChuspaDB/logs/` (Windows: `C:\Users\<usuario>\.ChuspaDB\logs\`) |

> Nota: en modo portable solo cambia la carpeta de datos de la aplicación (`conexiones.json` y demás archivos), que se crea junto al `.jar`. `logback.xml` escribe siempre en `${user.home}/.ChuspaDB/logs` porque Logback no conoce el modo portable. Para guardar los logs junto al ejecutable hay que usar un `logback.xml` externo (sección 5) con otra ruta en `LOG_DIR`.

## 4. Cambiar niveles por paquete

Edita `logback.xml` (o usa un archivo externo, ver sección 5). Ejemplos:

Más detalle solo para el código de ChuspaDB:

```xml
<logger name="edu.sisinf.chuspadb" level="DEBUG"/>
```

Detalle solo de un subpaquete:

```xml
<logger name="edu.sisinf.chuspadb.servicio" level="DEBUG"/>
<logger name="edu.sisinf.chuspadb.dao" level="INFO"/>
```

Silenciar una librería ruidosa:

```xml
<logger name="javafx" level="ERROR"/>
```

Niveles disponibles, de menor a mayor severidad: `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`. Usa `DEBUG` solo mientras diagnosticas y vuelve a `INFO` después.

## 5. Usar un archivo de configuración externo

No hace falta recompilar. Pasa la ruta al ejecutar:

```bash
java -Dlogback.configurationFile=/ruta/a/mi-logback.xml -jar chuspadb.jar
```

En Windows:

```bat
java -Dlogback.configurationFile=C:\ruta\mi-logback.xml -jar chuspadb.jar
```

Copia `logback.xml` como base y cambia solo los niveles que necesites.

## 6. Depuración JDBC sin exponer contraseñas

1. Sube el nivel del driver solo mientras diagnosticas:

```xml
<logger name="com.mysql" level="DEBUG"/>
```

2. ChuspaDB pasa el usuario y la contraseña al driver por separado y no los incluye en la URL JDBC. No agregues `user=` ni `password=` a la URL ni a sus parámetros: la URL se registra en nivel `DEBUG` y en algunos mensajes de error.
3. Las sentencias SQL pueden contener datos reales de tus tablas. Revisa el log antes de compartirlo.
4. Al terminar, vuelve el nivel a `WARN` y borra los logs de depuración.

## 7. Reglas de sanitización

En la versión actual, `Conexion.toString()` no incluye la contraseña. Para mantenerlo así:

1. Nunca registrar contraseñas, tokens, claves de API ni secretos.
2. No agregar `user=` ni `password=` a la URL JDBC ni a sus parámetros.
3. No registrar el resultado de `getPassword()` ni volcar el contenido de `conexiones.json`, porque guarda las contraseñas en texto plano.
4. En SQLite la URL incluye la ruta del archivo, que puede contener el nombre del usuario del sistema. Revísala antes de compartirla.
5. Las sentencias SQL pueden contener datos reales. Revisa el log antes de compartirlo.
6. Antes de adjuntar un log a un reporte, buscar valores sensibles y reemplazarlos por `***`.

Revisión rápida antes de compartir:

```bash
grep -n -i -E "password|passwd|pwd|token|secret|user=" chuspadb.log
```

## 8. Recolectar evidencia para un reporte de error

Incluye siempre: versión de ChuspaDB, sistema operativo, versión de Java, pasos para reproducir y los logs del momento del fallo.

### Linux / macOS

```bash
java -version
ls -lh ~/.ChuspaDB/logs/
tail -n 200 ~/.ChuspaDB/logs/chuspadb.log
tar czf chuspadb-logs.tar.gz -C ~/.ChuspaDB logs
```

Para capturar también la salida de consola:

```bash
java -jar chuspadb.jar 2>&1 | tee chuspadb-consola.txt
```

### Windows (PowerShell)

```powershell
java -version
Get-ChildItem "$env:USERPROFILE\.ChuspaDB\logs"
Get-Content "$env:USERPROFILE\.ChuspaDB\logs\chuspadb.log" -Tail 200
Compress-Archive -Path "$env:USERPROFILE\.ChuspaDB\logs\*" -DestinationPath "$env:USERPROFILE\Desktop\chuspadb-logs.zip"
```
Para capturar también la salida de consola:

```powershell
java -jar chuspadb.jar 2>&1 | Tee-Object chuspadb-consola.txt
```

Antes de adjuntar cualquier archivo, aplica la revisión de la sección 7.
