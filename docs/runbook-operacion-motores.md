# Runbook de operación y diagnóstico de motores JDBC

Guía operativa para diagnosticar fallos de conexión en **SQLite**, **MySQL 8** y **PostgreSQL 16** desde ChuspaDB.

## Índice

1. [Cómo usar este runbook](#1-cómo-usar-este-runbook)
2. [Diagnóstico base de red](#2-diagnóstico-base-de-red)
3. [Catálogo de errores](#3-catálogo-de-errores)
4. [Parámetros JDBC recomendados para TLS/SSL](#4-parámetros-jdbc-recomendados-para-tlsssl)
5. [Checklist de escalamiento](#5-checklist-de-escalamiento)

---

## 1. Cómo usar este runbook

Cada error sigue la misma estructura:

- **Síntoma**: mensaje que ve el usuario o el log.
- **Causa raíz**: por qué ocurre.
- **Verificación**: comando para confirmar la causa.
- **Solución**: pasos concretos.

Antes de cualquier caso, ejecuta el diagnóstico base de la sección 2.

## 2. Diagnóstico base de red

| Objetivo | Linux / macOS | Windows (PowerShell) |
|---|---|---|
| Puerto abierto (MySQL) | `nc -zv <host> 3306` | `Test-NetConnection <host> -Port 3306` |
| Puerto abierto (PostgreSQL) | `nc -zv <host> 5432` | `Test-NetConnection <host> -Port 5432` |
| Resolución DNS | `getent hosts <host>` | `Resolve-DnsName <host>` |
| Servicio activo | `systemctl status mysql` / `postgresql` | `Get-Service *mysql*, *postgres*` |

Logs principales:

| Motor | Ubicación habitual |
|---|---|
| MySQL 8 | `/var/log/mysql/error.log` (o `journalctl -u mysql`) |
| PostgreSQL 16 | `/var/log/postgresql/postgresql-16-main.log` |
| SQLite | No tiene servidor; revisar la excepción JDBC de la aplicación |

> Las rutas pueden variar según la distribución o el instalador. Confirma con
> `SHOW VARIABLES LIKE 'log_error';` (MySQL) o `SHOW log_directory;` (PostgreSQL).

## 3. Catálogo de errores

### 3.1 MySQL: `Public Key Retrieval is not allowed`

- **Síntoma**: `java.sql.SQLNonTransientConnectionException: Public Key Retrieval is not allowed`.
- **Causa raíz**: MySQL 8 usa `caching_sha2_password` por defecto. Sin TLS, el driver necesita pedir la clave pública RSA al servidor y, por seguridad, no lo hace salvo que se permita.
- **Verificación**:
  ```sql
  SELECT user, host, plugin FROM mysql.user WHERE user = '<usuario>';
  ```
- **Solución**:
  1. Preferida: habilitar TLS (sección 4) y usar `sslMode=VERIFY_CA` o `VERIFY_IDENTITY`.
  2. Solo en desarrollo local: añadir `allowPublicKeyRetrieval=true` a la URL.
  3. No usar `allowPublicKeyRetrieval=true` con `sslMode=DISABLED` en redes no confiables (expone el intercambio de credenciales a un atacante en la red).

### 3.2 MySQL: `Communications link failure` / `Connection refused`

- **Síntoma**: `CommunicationsException: Communications link failure`, causa `java.net.ConnectException: Connection refused`.
- **Causa raíz**: servicio caído, puerto incorrecto, firewall, o `bind-address` limitado a `127.0.0.1`.
- **Verificación**:
  ```bash
  nc -zv <host> 3306
  ```
  ```powershell
  Test-NetConnection <host> -Port 3306
  ```
  ```sql
  SHOW VARIABLES LIKE 'bind_address';
  SHOW VARIABLES LIKE 'port';
  ```
- **Solución**:
  1. Iniciar el servicio: `sudo systemctl start mysql`.
  2. Si el acceso es remoto, ajustar `bind-address` en `mysqld.cnf` y reiniciar.
  3. Abrir el puerto en el firewall (`ufw allow 3306/tcp` o regla de entrada en Windows).
  4. Confirmar host y puerto en la URL JDBC.

### 3.3 MySQL: `Access denied for user '...'@'...'`

- **Síntoma**: `SQLException: Access denied for user 'app'@'10.0.0.5' (using password: YES)`.
- **Causa raíz**: contraseña incorrecta, o el usuario existe pero no para el host de origen (`'app'@'localhost'` no es `'app'@'10.0.0.5'`).
- **Verificación**:
  ```sql
  SELECT user, host FROM mysql.user WHERE user = 'app';
  SHOW GRANTS FOR 'app'@'10.0.0.5';
  ```
- **Solución**:
  1. Crear o ajustar el usuario para el host correcto:
     ```sql
     CREATE USER 'app'@'10.0.0.5' IDENTIFIED BY '<clave>';
     GRANT SELECT, INSERT, UPDATE, DELETE ON chuspadb.* TO 'app'@'10.0.0.5';
     FLUSH PRIVILEGES;
     ```
  2. Verificar la contraseña con el cliente: `mysql -h <host> -u app -p`.

### 3.4 MySQL: `PKIX path building failed` / `SSLHandshakeException`

- **Síntoma**: `javax.net.ssl.SSLHandshakeException: PKIX path building failed: unable to find valid certification path`.
- **Causa raíz**: el certificado del servidor (o su CA) no está en el truststore de la JVM; certificado autofirmado o expirado.
- **Verificación**:
  ```bash
  openssl s_client -connect <host>:3306 -starttls mysql -showcerts
  ```
  ```sql
  SHOW STATUS LIKE 'Ssl_server_not_after';
  ```
- **Solución**:
  1. Importar la CA al truststore:
     ```bash
     keytool -importcert -alias chuspadb-ca -file ca.pem \
       -keystore truststore.jks -storepass <clave>
     ```
  2. Apuntar la JVM o la URL al truststore (sección 4).
  3. Si el certificado expiró, renovarlo y reiniciar MySQL.
  4. No usar `sslMode=REQUIRED` como parche permanente si se necesita validar identidad: no verifica el certificado.

### 3.5 PostgreSQL: `no pg_hba.conf entry for host ...`

- **Síntoma**: `FATAL: no pg_hba.conf entry for host "10.0.0.5", user "app", database "chuspadb", SSL off`.
- **Causa raíz**: `pg_hba.conf` no tiene una regla que acepte esa combinación de host, usuario, base de datos y modo SSL.
- **Verificación**:
  ```sql
  SHOW hba_file;
  SELECT line_number, type, database, user_name, address, auth_method, error
  FROM pg_hba_file_rules;
  ```
- **Solución**:
  1. Añadir una regla específica (evitar `0.0.0.0/0`):
     ```
     hostssl  chuspadb  app  10.0.0.0/24  scram-sha-256
     ```
  2. Recargar sin reiniciar: `SELECT pg_reload_conf();`
  3. Verificar de nuevo con `pg_hba_file_rules` que la columna `error` esté vacía.

### 3.6 PostgreSQL: `password authentication failed for user`

- **Síntoma**: `FATAL: password authentication failed for user "app"`.
- **Causa raíz**: contraseña incorrecta, o contraseña guardada con `md5` mientras `pg_hba.conf` exige `scram-sha-256` (o viceversa).
- **Verificación**:
  ```sql
  SHOW password_encryption;
  SELECT rolname, LEFT(rolpassword, 14) FROM pg_authid WHERE rolname = 'app';
  ```
  (requiere superusuario; el prefijo `SCRAM-SHA-256` o `md5` indica el formato).
- **Solución**:
  1. Con `password_encryption = scram-sha-256`, restablecer la clave:
     ```sql
     ALTER ROLE app PASSWORD '<nueva_clave>';
     ```
  2. Revisar el log de PostgreSQL: indica el método de autenticación esperado.
  3. Usar un driver JDBC PostgreSQL reciente (soporta SCRAM).

### 3.7 PostgreSQL: `Connection to host:5432 refused` / `The connection attempt failed`

- **Síntoma**: `org.postgresql.util.PSQLException: Connection to <host>:5432 refused. Check that the hostname and port are correct and that the postmaster is accepting TCP/IP connections.`
- **Causa raíz**: servicio detenido, `listen_addresses` solo en `localhost`, o firewall.
- **Verificación**:
  ```bash
  nc -zv <host> 5432
  ```
  ```powershell
  Test-NetConnection <host> -Port 5432
  ```
  ```sql
  SHOW listen_addresses;
  SHOW port;
  ```
- **Solución**:
  1. Iniciar el servicio: `sudo systemctl start postgresql`.
  2. Ajustar en `postgresql.conf`: `listen_addresses = '<ip_servidor>'` y reiniciar.
  3. Abrir el puerto 5432 en el firewall solo para las IP necesarias.

### 3.8 PostgreSQL: `The server requested SCRAM-based authentication, but no password was provided` / SSL requerido

- **Síntoma**: `FATAL: no pg_hba.conf entry ... SSL off` o `The server does not support SSL`.
- **Causa raíz**: la regla es `hostssl` pero el cliente se conecta sin SSL, o el servidor tiene `ssl = off`.
- **Verificación**:
  ```sql
  SHOW ssl;
  SELECT ssl, version, cipher FROM pg_stat_ssl WHERE pid = pg_backend_pid();
  ```
- **Solución**:
  1. Activar SSL en el servidor (`ssl = on`, `ssl_cert_file`, `ssl_key_file`) y reiniciar.
  2. Conectar con `sslmode=verify-full` y `sslrootcert` (sección 4).
  3. Confirmar que la clave privada tiene permisos `0600` y pertenece al usuario `postgres`.

### 3.9 SQLite: `database is locked` (`SQLITE_BUSY`)

- **Síntoma**: `org.sqlite.SQLiteException: [SQLITE_BUSY] The database file is locked`.
- **Causa raíz**: otra conexión o proceso mantiene un bloqueo de escritura; transacciones largas o sin `commit`/`close`.
- **Verificación**:
  ```bash
  lsof <ruta>/chuspadb.db        # Linux/macOS
  fuser -v <ruta>/chuspadb.db    # Linux
  ```
  ```powershell
  Get-Process | Where-Object { $_.Modules.FileName -like "*chuspadb.db*" }
  ```
  ```sql
  PRAGMA journal_mode;
  PRAGMA busy_timeout;
  ```
- **Solución**:
  1. Cerrar procesos que mantienen el archivo abierto (DB Browser, otra instancia de la aplicación).
  2. Activar WAL para permitir lecturas concurrentes: `PRAGMA journal_mode=WAL;`
  3. Definir un tiempo de espera: `PRAGMA busy_timeout=5000;` (o `busy_timeout` en la configuración del driver).
  4. Asegurar que toda conexión, `Statement` y `ResultSet` se cierre (try-with-resources) y que las transacciones sean cortas.

### 3.10 SQLite: `unable to open database file` (`SQLITE_CANTOPEN`)

- **Síntoma**: `[SQLITE_CANTOPEN] Unable to open the database file`.
- **Causa raíz**: ruta inexistente, directorio sin permisos de escritura (SQLite necesita crear archivos `-journal`/`-wal`), o ruta relativa resuelta desde otro directorio de trabajo.
- **Verificación**:
  ```bash
  ls -l <ruta>/chuspadb.db
  ls -ld <ruta>
  ```
  ```powershell
  Get-Acl <ruta>\chuspadb.db | Format-List
  ```
- **Solución**:
  1. Usar ruta absoluta: `jdbc:sqlite:/ruta/absoluta/chuspadb.db`.
  2. Crear el directorio si no existe y otorgar permisos de escritura al usuario que ejecuta la aplicación.
  3. Evitar rutas en unidades de red o carpetas sincronizadas (OneDrive, Dropbox): los bloqueos de archivo no son fiables.

## 4. Parámetros JDBC recomendados para TLS/SSL

### MySQL 8 (Connector/J)

```
jdbc:mysql://<host>:3306/chuspadb?sslMode=VERIFY_CA&trustCertificateKeyStoreUrl=file:/ruta/truststore.jks&trustCertificateKeyStorePassword=<clave>&connectTimeout=5000&socketTimeout=30000
```

| Parámetro | Valor recomendado | Nota |
|---|---|---|
| `sslMode` | `VERIFY_CA` (mínimo) o `VERIFY_IDENTITY` | `VERIFY_IDENTITY` valida también el nombre del host; preferido en producción |
| `trustCertificateKeyStoreUrl` | `file:/ruta/truststore.jks` | Truststore con la CA |
| `allowPublicKeyRetrieval` | `false` (por defecto) | `true` solo en desarrollo local sin TLS |
| `connectTimeout` / `socketTimeout` | `5000` / `30000` ms | Evita bloqueos indefinidos |

### PostgreSQL 16 (pgjdbc)

```
jdbc:postgresql://<host>:5432/chuspadb?sslmode=verify-full&sslrootcert=/ruta/ca.pem&connectTimeout=5&socketTimeout=30
```

| Parámetro | Valor recomendado | Nota |
|---|---|---|
| `sslmode` | `verify-full` | Valida cadena y nombre de host; `require` no valida el certificado |
| `sslrootcert` | `/ruta/ca.pem` | CA que firmó el certificado del servidor |
| `sslcert` / `sslkey` | Ruta de cert/clave de cliente | Solo si se usa autenticación por certificado (`clientcert`) |
| `connectTimeout` / `socketTimeout` | `5` / `30` s | Valores en segundos |

### SQLite

SQLite no usa TLS (es un archivo local). Parámetros útiles:

```
jdbc:sqlite:/ruta/absoluta/chuspadb.db
```

Aplicar al abrir la conexión: `PRAGMA journal_mode=WAL; PRAGMA busy_timeout=5000; PRAGMA foreign_keys=ON;`

> No guardar contraseñas ni rutas de truststore reales en el repositorio. Usar variables de entorno o un archivo de configuración fuera del control de versiones.

## 5. Checklist de escalamiento

Si el problema persiste, recopilar antes de escalar:

1. Mensaje de error completo (con `Caused by`).
2. URL JDBC con la contraseña censurada.
3. Versión del motor y del driver JDBC.
4. Resultado de `nc` / `Test-NetConnection`.
5. Últimas 50 líneas del log del motor en el momento del fallo.
