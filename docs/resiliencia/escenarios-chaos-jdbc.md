# Escenarios de Chaos Testing para conexiones JDBC

## 1. Objetivo

Definir pruebas controladas de tolerancia a fallos para comprobar que ChuspaDB puede gestionar interrupciones de red, indisponibilidad de motores de bases de datos y errores de almacenamiento sin congelar la interfaz JavaFX ni provocar corrupción de archivos locales.

Las pruebas deben ejecutarse en un entorno aislado, utilizando contenedores, bases de datos y archivos de prueba. No deben utilizarse conexiones ni datos de producción.

## 2. Alcance

Se consideran los siguientes componentes:

- Conexiones JDBC con MySQL 8 y PostgreSQL 16.
- Bases de datos SQLite locales.
- Ejecución asíncrona de consultas.
- Exportación de resultados a archivos XLSX.
- Persistencia de conexiones en `conexiones.json`.
- Gestión de errores y recuperación desde la interfaz JavaFX.

## 3. Condiciones generales de ejecución

Antes de ejecutar las pruebas:

1. Utilizar una instancia de ChuspaDB configurada para pruebas.
2. Preparar contenedores independientes de MySQL y PostgreSQL.
3. Crear bases de datos y usuarios exclusivos para las pruebas.
4. Utilizar una copia de una base SQLite, nunca el archivo original del usuario.
5. Realizar una copia de seguridad de `conexiones.json`.
6. Registrar el comportamiento de la interfaz, los mensajes mostrados y los errores generados.

Para comprobar la disponibilidad de los contenedores:

```bash
docker ps
```

Para identificar los nombres de los contenedores:

```bash
docker ps --format "table {{.Names}}\t{{.Image}}\t{{.Status}}"
```

Los comandos de este documento utilizan los marcadores `<contenedor-mysql>` y `<contenedor-postgres>`. Deben sustituirse por los nombres reales de los contenedores de prueba.

## 4. Escenarios de Chaos Testing

### Escenario 1. Pausa del contenedor MySQL durante una consulta asíncrona

**Objetivo:** comprobar el comportamiento de ChuspaDB cuando el motor MySQL deja temporalmente de responder durante la ejecución de una consulta.

**Preparación:**

- Iniciar el contenedor MySQL.
- Configurar una conexión JDBC válida.
- Preparar una consulta de duración suficiente para permitir la inyección del fallo.

**Inyección del fallo:**

1. Ejecutar una consulta desde ChuspaDB.
2. Mientras la consulta se encuentra en ejecución, pausar el contenedor:

```bash
docker pause <contenedor-mysql>
```

3. Observar el comportamiento de la aplicación.
4. Restaurar el contenedor:

```bash
docker unpause <contenedor-mysql>
```

**Resultado esperado:**

- La interfaz JavaFX continúa respondiendo a las interacciones.
- La aplicación no queda congelada mientras espera la respuesta JDBC.
- Se informa al usuario de que la conexión presenta un problema.
- La operación fallida no presenta resultados parciales como si fuera completa.
- La conexión puede recuperarse mediante la opción de reconexión y una nueva ejecución de la consulta.

### Escenario 2. Detención del contenedor MySQL durante una consulta asíncrona

**Objetivo:** verificar la gestión de una interrupción abrupta del servicio MySQL.

**Preparación:**

- Iniciar MySQL y establecer una conexión desde ChuspaDB.
- Preparar una consulta de duración suficiente.

**Inyección del fallo:**

1. Ejecutar la consulta.
2. Detener el contenedor mientras se ejecuta:

```bash
docker stop --time 5 <contenedor-mysql>
```

3. Observar la respuesta de ChuspaDB.
4. Iniciar nuevamente el contenedor:

```bash
docker start <contenedor-mysql>
```

**Resultado esperado:**

- La aplicación detecta el fallo de conexión.
- Se muestra un mensaje comprensible para el usuario.
- La interfaz permanece operativa.
- No se presentan resultados incompletos como resultados válidos.
- Una vez disponible el motor, el usuario puede reconectar y volver a ejecutar la operación.

### Escenario 3. Pausa del contenedor PostgreSQL durante una consulta asíncrona

**Objetivo:** comprobar que la gestión de interrupciones funciona también con conexiones PostgreSQL.

**Preparación:**

- Iniciar PostgreSQL.
- Configurar una conexión JDBC válida.
- Preparar una consulta de duración suficiente.

**Inyección del fallo:**

1. Ejecutar la consulta desde ChuspaDB.
2. Pausar el contenedor durante su ejecución:

```bash
docker pause <contenedor-postgres>
```

3. Observar la interfaz y el tratamiento del error.
4. Restaurar el servicio:

```bash
docker unpause <contenedor-postgres>
```

**Resultado esperado:**

- La aplicación no bloquea el hilo de interfaz JavaFX.
- El fallo se comunica mediante un mensaje claro.
- La operación interrumpida no se presenta como exitosa.
- El usuario puede recuperar la conexión cuando PostgreSQL vuelva a estar disponible.

### Escenario 4. Detención del contenedor PostgreSQL durante una consulta asíncrona

**Objetivo:** evaluar la recuperación ante la detención inesperada del motor PostgreSQL.

**Preparación:**

- Iniciar el contenedor PostgreSQL.
- Establecer una conexión desde ChuspaDB.
- Preparar una consulta de duración suficiente.

**Inyección del fallo:**

1. Ejecutar la consulta.
2. Detener PostgreSQL:

```bash
docker stop --time 5 <contenedor-postgres>
```

3. Comprobar la respuesta de la aplicación.
4. Iniciar nuevamente el contenedor:

```bash
docker start <contenedor-postgres>
```

**Resultado esperado:**

- Se detecta la pérdida de conexión.
- La interfaz JavaFX continúa respondiendo.
- El usuario recibe información clara sobre el problema.
- La conexión puede restablecerse cuando el motor esté disponible.
- Las demás conexiones independientes no deben verse afectadas por la interrupción.

### Escenario 5. Bloqueo del archivo SQLite por otro proceso

**Objetivo:** verificar que ChuspaDB gestiona correctamente los bloqueos de archivos SQLite.

**Preparación:**

- Crear una copia de una base de datos SQLite de prueba.
- Configurar ChuspaDB para utilizar esa copia.
- Tener instalado Python 3 para generar el bloqueo controlado.

**Inyección del fallo:**

1. Abrir Git Bash en el entorno de pruebas.
2. Ejecutar el siguiente script, sustituyendo la ruta por la de la base SQLite de prueba:

```bash
python - <<'PY'
import sqlite3
import time

ruta = "ruta/a/base_prueba.db"
conexion = sqlite3.connect(ruta, timeout=1)

conexion.execute("BEGIN EXCLUSIVE")
print("Bloqueo SQLite activo. Presiona Ctrl+C para liberarlo.")

try:
    while True:
        time.sleep(1)
except KeyboardInterrupt:
    conexion.rollback()
    conexion.close()
    print("Bloqueo liberado.")
PY
```

3. Mientras el proceso mantiene el bloqueo, intentar ejecutar una consulta desde ChuspaDB.
4. Presionar `Ctrl+C` en Git Bash para liberar el bloqueo.

**Resultado esperado:**

- ChuspaDB identifica el problema de bloqueo SQLite.
- Se comunica el error al usuario sin congelar la interfaz.
- No se corrompe la base de datos.
- Una vez liberado el bloqueo, el usuario puede volver a ejecutar la consulta.

### Escenario 6. Espacio insuficiente durante la exportación XLSX

**Objetivo:** comprobar el comportamiento de ChuspaDB cuando no existe espacio suficiente para completar una exportación.

**Preparación:**

- Preparar una consulta con resultados suficientes para generar un archivo XLSX.
- Utilizar un entorno de pruebas con un volumen o sistema de archivos dedicado y una cuota de almacenamiento limitada.
- Confirmar que el espacio disponible es insuficiente para completar la exportación.

**Inyección del fallo:**

1. Seleccionar los resultados de una consulta.
2. Iniciar la exportación en formato XLSX.
3. Provocar el agotamiento del espacio disponible en el volumen de pruebas durante la escritura.
4. Observar el comportamiento de la aplicación.

Para verificar el espacio disponible en sistemas Linux:

```bash
df -h
```

**Resultado esperado:**

- La exportación se interrumpe y se informa del error de persistencia.
- La interfaz JavaFX permanece operativa.
- Se muestra un mensaje claro indicando que no fue posible completar la exportación.
- No se presenta un archivo incompleto como si fuera válido.
- Si queda un archivo parcial, puede identificarse y eliminarse de forma segura.
- Después de liberar espacio, el usuario puede repetir la exportación.

**Precaución:** no se debe llenar el disco principal del equipo. La prueba debe realizarse únicamente sobre un volumen de pruebas aislado.

### Escenario 7. Archivo conexiones.json truncado

**Objetivo:** verificar el comportamiento de ChuspaDB cuando el archivo local de configuración de conexiones está incompleto o dañado.

**Preparación:**

- Identificar la ubicación del archivo `conexiones.json` utilizado por la instancia de pruebas.
- Cerrar ChuspaDB.
- Crear una copia de seguridad del archivo original.

**Inyección del fallo:**

1. Trabajar únicamente sobre una copia del archivo dentro del perfil de pruebas.
2. Truncar el contenido de la copia:

```bash
: > conexiones.json
```

3. Iniciar ChuspaDB utilizando el perfil de pruebas.
4. Observar el comportamiento durante la carga de las conexiones.

**Resultado esperado:**

- La aplicación gestiona el error de lectura o deserialización.
- No se produce un bloqueo de la interfaz.
- El usuario recibe información clara sobre el problema de configuración.
- La aplicación puede iniciarse sin cargar las conexiones dañadas.
- Los datos almacenados en los motores de bases de datos permanecen intactos.
- El archivo original puede restaurarse desde la copia de seguridad.

**Precaución:** el comando de truncamiento debe ejecutarse únicamente dentro del directorio de pruebas y nunca sobre el archivo original del usuario.

### Escenario 8. Revocación de credenciales de conexión

**Objetivo:** comprobar la respuesta de ChuspaDB cuando las credenciales de un usuario de base de datos dejan de ser válidas.

**Preparación:**

- Crear un usuario exclusivo para pruebas en MySQL o PostgreSQL.
- Configurar una conexión JDBC utilizando ese usuario.
- Confirmar que la conexión funciona antes de inyectar el fallo.

**Inyección del fallo:**

Para MySQL, desde una sesión administrativa del entorno de pruebas:

```sql
ALTER USER 'usuario_prueba'@'%' ACCOUNT LOCK;
```

Para PostgreSQL:

```sql
ALTER ROLE usuario_prueba NOLOGIN;
```

1. Intentar ejecutar una nueva consulta desde ChuspaDB.
2. Observar el mensaje y el comportamiento de la aplicación.
3. Restaurar el acceso al usuario de pruebas.

Para MySQL:

```sql
ALTER USER 'usuario_prueba'@'%' ACCOUNT UNLOCK;
```

Para PostgreSQL:

```sql
ALTER ROLE usuario_prueba LOGIN;
```

**Resultado esperado:**

- La conexión falla por un problema de autenticación o autorización.
- ChuspaDB muestra un mensaje comprensible.
- La interfaz permanece operativa.
- Las credenciales no se muestran en los mensajes de error ni en los registros.
- El usuario puede corregir las credenciales y volver a conectarse.

**Precaución:** utilizar exclusivamente usuarios desechables del entorno de pruebas. No modificar cuentas de producción.

### Escenario 9. Interrupción de red durante una consulta JDBC

**Objetivo:** evaluar la respuesta de ChuspaDB cuando se pierde la comunicación de red con un motor remoto.

**Preparación:**

- Utilizar un contenedor MySQL o PostgreSQL de pruebas.
- Conectar ChuspaDB al motor.
- Preparar una consulta de duración suficiente.

**Inyección del fallo:**

1. Ejecutar la consulta desde ChuspaDB.
2. Desconectar de la red Docker el contenedor de pruebas:

```bash
docker network disconnect <red-pruebas> <contenedor-mysql>
```

3. Observar la respuesta de la aplicación.
4. Restaurar la conexión a la red:

```bash
docker network connect <red-pruebas> <contenedor-mysql>
```

**Resultado esperado:**

- La aplicación detecta el fallo de comunicación.
- La operación interrumpida se informa como fallida.
- La interfaz JavaFX sigue respondiendo.
- Las conexiones independientes continúan funcionando.
- Después de recuperar la conectividad, el usuario puede reconectar y ejecutar nuevamente la consulta.

**Precaución:** utilizar una red Docker dedicada. No desconectar contenedores ajenos a la prueba.

## 5. Verificaciones comunes

En todos los escenarios se deben comprobar los siguientes aspectos:

| Verificación | Resultado esperado |
|---|---|
| Interfaz JavaFX | Permanece operativa y no se congela. |
| Mensajes de error | Son claros y comprensibles para el usuario. |
| Consultas interrumpidas | No se presentan como operaciones exitosas. |
| Resultados parciales | No se muestran como resultados completos. |
| Conexiones independientes | Continúan funcionando cuando no están afectadas por el fallo. |
| Recuperación | Es posible reconectar o repetir la operación cuando desaparece la causa. |
| Archivos locales | No se produce corrupción de archivos ajenos a la prueba. |
| Credenciales | No se exponen en mensajes ni registros. |

## 6. Registro de resultados

Cada ejecución debe documentarse utilizando la siguiente información:

| Campo | Descripción |
|---|---|
| Escenario | Nombre o número de la prueba. |
| Fecha | Fecha de ejecución. |
| Entorno | Motor, versión y configuración utilizada. |
| Fallo inyectado | Acción realizada para provocar el fallo. |
| Resultado observado | Comportamiento real de ChuspaDB. |
| Resultado esperado | Comportamiento definido en este documento. |
| Estado | Aprobado, fallido o pendiente. |
| Observaciones | Errores, mensajes y problemas encontrados. |

## 7. Criterios de aceptación

El plan se considera cubierto cuando:

- Se encuentran definidos al menos ocho escenarios de Chaos Testing.
- Cada escenario describe preparación, inyección del fallo y resultado esperado.
- Se incluyen comandos para provocar fallos controlados en los motores de bases de datos.
- Se comprueba explícitamente que la interfaz JavaFX no se bloquea.
- Se verifica que los mensajes de error sean comprensibles.
- Se comprueba que los archivos locales no sufran daños fuera del alcance de la prueba.
- Se documenta el procedimiento de recuperación cuando corresponde.
- Las pruebas se realizan en entornos aislados y sin afectar datos de producción.

## 8. Consideraciones de seguridad

- No ejecutar pruebas de Chaos Testing sobre bases de datos de producción.
- No utilizar credenciales reales en los ejemplos o registros.
- Realizar copias de seguridad antes de modificar archivos locales.
- No provocar agotamiento de espacio en el disco principal.
- Utilizar contenedores y redes dedicados para las pruebas.
- Restaurar los servicios y recursos modificados al finalizar cada escenario.
