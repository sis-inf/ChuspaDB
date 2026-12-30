# Plan de pruebas manuales: conexiones MySQL y PostgreSQL

## 1. Objetivo y alcance

**Objetivo:** verificar de forma manual y homogénea el comportamiento de ChuspaDB al conectarse a MySQL y PostgreSQL vía JDBC.

**Cubierto** (implementación vigente en `dev`):
- `src/main/java/edu/sisinf/estante/core/ConnectionProvider.java`
- `src/main/java/edu/sisinf/estante/dao/ConexionDAOMySQL.java`
- `src/main/java/edu/sisinf/estante/dao/ConexionDAOPostgreSQL.java`
- Pantalla/diálogo de nueva conexión, botón "Probar conexión", conectar, desconectar y cerrar la aplicación.

**Fuera de alcance:**
- SQLite (ver `conexiones-sqlite.md`).
- Editor SQL, exploración de esquemas, rendimiento y SSL/TLS.
- Pruebas automatizadas.

## 2. Entorno y precondiciones

- JDK 25 (requerido por JavaFX 27 en `dev`; con JDK 17 la aplicación no inicia), Maven 3.8+, Docker (o instancias locales).
- Verificar versiones antes de empezar: `java -version` (debe mostrar 25.x), `mvn -v` (debe usar ese mismo JDK; si no, ajustar `JAVA_HOME`) y `docker --version`.
- Compilar ChuspaDB desde `dev`: `mvn -q clean package -DskipTests`.
- Iniciar la aplicación: `java -jar target/chuspadb-0.1.0.jar`.
- Registrar el commit probado: `git rev-parse HEAD`.

```bash
docker run -d --name chuspa-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=chuspa_test \
  -e MYSQL_USER=chuspa -e MYSQL_PASSWORD=chuspa123 mysql:8

docker run -d --name chuspa-pg -p 5432:5432 \
  -e POSTGRES_DB=chuspa_test -e POSTGRES_USER=chuspa \
  -e POSTGRES_PASSWORD=chuspa123 postgres:16
```

| Parámetro | MySQL | PostgreSQL |
|---|---|---|
| Host | localhost | localhost |
| Puerto | 3306 | 5432 |
| Base | chuspa_test | chuspa_test |
| Usuario | chuspa | chuspa |
| Contraseña | chuspa123 | chuspa123 |

## 3. Insumos embebidos (script DDL+DML compatible con MySQL y PostgreSQL)

```sql
DROP TABLE IF EXISTS detalle_pedido;
DROP TABLE IF EXISTS pedido;
DROP TABLE IF EXISTS cliente;

CREATE TABLE cliente (
  id INTEGER PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL,
  email VARCHAR(120)
);

CREATE TABLE pedido (
  id INTEGER PRIMARY KEY,
  cliente_id INTEGER NOT NULL,
  total DECIMAL(10,2) NOT NULL,
  FOREIGN KEY (cliente_id) REFERENCES cliente(id)
);

INSERT INTO cliente (id, nombre, email) VALUES (1, 'Ana Rojas', 'ana@test.com');
INSERT INTO cliente (id, nombre, email) VALUES (2, 'Luis Mamani', 'luis@test.com');
INSERT INTO pedido (id, cliente_id, total) VALUES (1, 1, 150.50);
INSERT INTO pedido (id, cliente_id, total) VALUES (2, 2, 75.00);
```

Carga en MySQL: `docker exec -i chuspa-mysql mysql -uchuspa -pchuspa123 chuspa_test < esquema.sql`
Carga en PostgreSQL: `docker exec -i chuspa-pg psql -U chuspa -d chuspa_test < esquema.sql`

## 4. Casos de prueba

| ID | Tipo | Escenario |
|---|---|---|
| DB-REMOTO-01 | Válido | Conexión exitosa a MySQL |
| DB-REMOTO-02 | Válido | Conexión exitosa a PostgreSQL |
| DB-REMOTO-03 | Inválido | MySQL con puerto incorrecto |
| DB-REMOTO-04 | Inválido | PostgreSQL con puerto incorrecto |
| DB-REMOTO-05 | Inválido | MySQL con host inalcanzable |
| DB-REMOTO-06 | Inválido | PostgreSQL con host inalcanzable |
| DB-REMOTO-07 | Inválido | MySQL con credenciales inválidas |
| DB-REMOTO-08 | Inválido | PostgreSQL con credenciales inválidas |
| DB-REMOTO-09 | Inválido | MySQL con base inexistente |
| DB-REMOTO-10 | Inválido | PostgreSQL con base inexistente |
| DB-REMOTO-11 | Borde | Pérdida de conexión en MySQL con sesión activa |
| DB-REMOTO-12 | Borde | Pérdida de conexión en PostgreSQL con sesión activa |
| DB-REMOTO-13 | Válido | Cierre limpio de sesión MySQL |
| DB-REMOTO-14 | Válido | Cierre limpio de sesión PostgreSQL |
| DB-REMOTO-15 | Borde | Contraseña vacía en PostgreSQL |

### DB-REMOTO-01: Conexión exitosa a MySQL
- **Tipo:** Válido
- **Datos:** host `localhost`, puerto `3306`, base `chuspa_test`, usuario `chuspa`, contraseña `chuspa123`.
- **Pasos:**
  1. Iniciar `chuspa-mysql` y cargar el script de la sección 3.
  2. Abrir ChuspaDB y crear una conexión nueva de tipo MySQL con los datos indicados.
  3. Pulsar "Probar conexión".
  4. Pulsar "Conectar".
- **Resultado esperado:** la prueba informa éxito, la conexión aparece como activa y se listan las tablas `cliente` y `pedido`.

### DB-REMOTO-02: Conexión exitosa a PostgreSQL
- **Tipo:** Válido
- **Datos:** host `localhost`, puerto `5432`, base `chuspa_test`, usuario `chuspa`, contraseña `chuspa123`.
- **Pasos:**
  1. Iniciar `chuspa-pg` y cargar el script de la sección 3.
  2. Crear una conexión nueva de tipo PostgreSQL con los datos indicados.
  3. Pulsar "Probar conexión".
  4. Pulsar "Conectar".
- **Resultado esperado:** éxito, conexión activa y tablas `cliente` y `pedido` visibles.

### DB-REMOTO-03: MySQL con puerto incorrecto
- **Tipo:** Inválido
- **Datos:** igual que 01, pero puerto `3399`.
- **Pasos:**
  1. Crear la conexión MySQL con puerto `3399`.
  2. Pulsar "Probar conexión".
- **Resultado esperado:** error de conexión rechazada (verificar mensaje contra `ConexionDAOMySQL`), sin conexión activa, la aplicación sigue respondiendo y no hay bloqueo prolongado.

### DB-REMOTO-04: PostgreSQL con puerto incorrecto
- **Tipo:** Inválido
- **Datos:** igual que 02, pero puerto `5499`.
- **Pasos:** igual que 03 con PostgreSQL.
- **Resultado esperado:** error de conexión rechazada, sin conexión activa, aplicación estable.

### DB-REMOTO-05: MySQL con host inalcanzable
- **Tipo:** Inválido
- **Datos:** host `10.255.255.1`, puerto `3306`, resto igual que 01.
- **Pasos:**
  1. Crear la conexión con ese host.
  2. Pulsar "Probar conexión" y cronometrar.
- **Resultado esperado:** error de timeout o host inalcanzable, la UI no queda congelada de forma indefinida y no hay conexión activa. Registrar el tiempo real de espera.

### DB-REMOTO-06: PostgreSQL con host inalcanzable
- **Tipo:** Inválido
- **Datos:** host `10.255.255.1`, puerto `5432`, resto igual que 02.
- **Pasos:** igual que 05.
- **Resultado esperado:** igual que 05.

### DB-REMOTO-07: MySQL con credenciales inválidas
- **Tipo:** Inválido
- **Datos:** usuario `chuspa`, contraseña `incorrecta`, resto igual que 01.
- **Pasos:**
  1. Crear la conexión con esa contraseña.
  2. Pulsar "Probar conexión".
- **Resultado esperado:** error de acceso denegado, sin conexión activa y sin mostrar la contraseña en mensajes ni logs.

### DB-REMOTO-08: PostgreSQL con credenciales inválidas
- **Tipo:** Inválido
- **Datos:** usuario `chuspa`, contraseña `incorrecta`, resto igual que 02.
- **Pasos:** igual que 07.
- **Resultado esperado:** error de autenticación fallida, sin conexión activa y sin exponer la contraseña.

### DB-REMOTO-09: MySQL con base inexistente
- **Tipo:** Inválido
- **Datos:** base `no_existe_db`, resto igual que 01.
- **Pasos:** crear la conexión y pulsar "Probar conexión".
- **Resultado esperado:** error de base desconocida, sin conexión activa.

### DB-REMOTO-10: PostgreSQL con base inexistente
- **Tipo:** Inválido
- **Datos:** base `no_existe_db`, resto igual que 02.
- **Pasos:** igual que 09.
- **Resultado esperado:** error de que la base no existe, sin conexión activa.

### DB-REMOTO-11: Pérdida de conexión en MySQL
- **Tipo:** Borde
- **Datos:** conexión de DB-REMOTO-01 activa; consulta `SELECT * FROM cliente`.
- **Pasos:**
  1. Conectar y ejecutar la consulta (devuelve 2 filas).
  2. Ejecutar `docker stop chuspa-mysql`.
  3. Volver a ejecutar la consulta.
  4. Ejecutar `docker start chuspa-mysql` y reconectar.
- **Resultado esperado:** el paso 3 muestra error de enlace de comunicaciones sin cerrar la aplicación. Tras el paso 4 se puede reconectar y la consulta devuelve 2 filas.

### DB-REMOTO-12: Pérdida de conexión en PostgreSQL
- **Tipo:** Borde
- **Datos:** conexión de DB-REMOTO-02 activa; consulta `SELECT * FROM cliente`.
- **Pasos:** igual que 11 con `chuspa-pg`.
- **Resultado esperado:** error de conexión cerrada o fallida sin caída de la aplicación; reconexión exitosa.

### DB-REMOTO-13: Cierre limpio de sesión MySQL
- **Tipo:** Válido
- **Datos:** conexión de DB-REMOTO-01 activa.
- **Pasos:**
  1. Conectar y ejecutar `SELECT 1`.
  2. En el contenedor: `docker exec chuspa-mysql mysql -uroot -proot -e "SHOW PROCESSLIST;"` y anotar la sesión de `chuspa`.
  3. Desconectar desde ChuspaDB (o cerrar la aplicación).
  4. Repetir `SHOW PROCESSLIST;`.
- **Resultado esperado:** la sesión de `chuspa` desaparece tras desconectar y la interfaz marca la conexión como inactiva.

### DB-REMOTO-14: Cierre limpio de sesión PostgreSQL
- **Tipo:** Válido
- **Datos:** conexión de DB-REMOTO-02 activa.
- **Pasos:**
  1. Conectar y ejecutar `SELECT 1`.
  2. `docker exec chuspa-pg psql -U chuspa -d chuspa_test -c "SELECT usename, state FROM pg_stat_activity WHERE datname='chuspa_test';"`
  3. Desconectar desde ChuspaDB.
  4. Repetir la consulta del paso 2.
- **Resultado esperado:** la sesión de la aplicación desaparece tras desconectar.

### DB-REMOTO-15: Contraseña vacía en PostgreSQL
- **Tipo:** Borde
- **Datos:** contraseña vacía, resto igual que 02.
- **Pasos:** crear la conexión con la contraseña en blanco y pulsar "Probar conexión".
- **Resultado esperado:** la validación del formulario o el motor rechaza la conexión con mensaje claro; no hay conexión activa ni excepción sin controlar.

## 5. Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
|---|---|---|---|---|
| DB-REMOTO-01 | | | | |
| DB-REMOTO-02 | | | | |
| DB-REMOTO-03 | | | | |
| DB-REMOTO-04 | | | | |
| DB-REMOTO-05 | | | | |
| DB-REMOTO-06 | | | | |
| DB-REMOTO-07 | | | | |
| DB-REMOTO-08 | | | | |
| DB-REMOTO-09 | | | | |
| DB-REMOTO-10 | | | | |
| DB-REMOTO-11 | | | | |
| DB-REMOTO-12 | | | | |
| DB-REMOTO-13 | | | | |
| DB-REMOTO-14 | | | | |
| DB-REMOTO-15 | | | | |
