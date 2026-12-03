# Guía DBAdmin: datasets semilla, pruebas de carga y respaldos

Guía para quien administra las bases de datos de ChuspaDB. Centraliza cómo inicializar los datasets semilla, cómo generar volumen para pruebas de carga y cómo respaldar y restaurar los tres motores soportados: SQLite, MySQL y PostgreSQL.

## 1. Estructura de `data/`

| Ruta | Contenido actual | Uso |
|------|------------------|-----|
| `data/raw/` | `seed_sqlite_academico.sql`, `seed_mysql_academico.sql`, `seed_postgresql_academico.sql` | Datos originales sin modificar: scripts que crean y llenan el esquema académico de prueba |
| `data/processed/` | Solo `.gitkeep` | Reservado para datos transformados a partir de `data/raw/`. Hoy está vacío |
| `data/analysis/` | Esta guía y `.gitkeep` | Reportes, gráficos y resultados de análisis. Esta guía es el primer documento |

Los datos de ejemplo para demostrar la aplicación (`datos-prueba.sql`, `conexiones-ejemplo.json`) viven en `examples/`, no en `data/`. Ver `data/README.md` y `examples/README.md`.

## 2. Datasets semilla

Los tres scripts crean el mismo esquema académico y lo llenan con registros semilla:

- Tablas: `carreras`, `docentes`, `estudiantes`, `materias`, `inscripciones`.
- Una vista: `vista_inscripciones_detalle`.
- Cada script es **idempotente**: se puede volver a ejecutar porque elimina la vista y las tablas antes de crearlas.

> ⚠️ **Idempotente significa que borra.** Cada script ejecuta `DROP TABLE IF EXISTS` sobre esas cinco tablas. No lo cargues sobre una base que tenga tablas con esos nombres y datos que quieras conservar.

Variantes por motor:

| Motor | Archivo | Particularidades |
|-------|---------|------------------|
| SQLite | `seed_sqlite_academico.sql` | Activa `PRAGMA foreign_keys = ON`; las fechas son `TEXT` |
| MySQL 8 | `seed_mysql_academico.sql` | Tablas `InnoDB`, `utf8mb4`. La base de datos debe existir antes de cargar |
| PostgreSQL 16 | `seed_postgresql_academico.sql` | Crea y usa el esquema `academico`; identidades generadas, `TIMESTAMPTZ` y `JSONB` |

### SQLite

Desde la raíz del repositorio:

```bash
sqlite3 academico.db < data/raw/seed_sqlite_academico.sql
```

Verificación rápida:

```bash
sqlite3 academico.db "SELECT COUNT(*) FROM estudiantes;"
```

### MySQL

Crea la base de datos y carga el seed:

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS academico CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p academico < data/raw/seed_mysql_academico.sql
```

Alternativa con contenedor, que ejecuta el script al inicializarse:

```bash
docker run -e MYSQL_ROOT_PASSWORD=secreto -e MYSQL_DATABASE=academico \
  -v "$(pwd)/data/raw/seed_mysql_academico.sql":/docker-entrypoint-initdb.d/seed.sql \
  -p 3306:3306 mysql:8
```

### PostgreSQL

Crea la base de datos y carga el seed (el script crea el esquema `academico`):

```bash
createdb -U postgres academico
psql -U postgres -d academico -v ON_ERROR_STOP=1 -f data/raw/seed_postgresql_academico.sql
```

Alternativa con contenedor:

```bash
docker run -e POSTGRES_PASSWORD=secreto -e POSTGRES_DB=academico \
  -v "$(pwd)/data/raw/seed_postgresql_academico.sql":/docker-entrypoint-initdb.d/seed.sql \
  -p 5432:5432 postgres:16
```

> Las contraseñas de estos ejemplos (`secreto`) son solo para contenedores desechables de prueba. No las reutilices en bases reales.

## 3. Prueba de carga de 50 000 filas

`tests/performance/benchmark_exportadores.md` define escenarios de 10 000, 50 000 y 100 000 filas y menciona el dataset `carga_masiva_stress.sql`. **Ese script no está versionado en el repositorio.** Mientras no exista, se puede generar el volumen con SQL sobre la tabla `estudiantes` del seed, como se muestra abajo.

Criterios comunes a los tres motores:

- Cargar primero el seed del motor (sección 2).
- Las filas generadas usan matrícula `STR-000001` a `STR-050000` e identificadores desde `100001`, así se distinguen de los registros semilla y se pueden borrar sin tocar el resto.
- Los correos usan el dominio reservado `example.test`; no hay datos personales reales.
- Para otros volúmenes (10 000 o 100 000) basta con cambiar el `50000`.

### SQLite

```sql
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 50000)
INSERT INTO estudiantes (id, matricula, nombres, apellidos, email, telefono, fecha_nacimiento, fecha_ingreso, carrera_id)
SELECT 100000 + i, printf('STR-%06d', i), 'Nombre' || i, 'Apellido' || i,
       'stress' || i || '@example.test', NULL, '2000-01-01', '2020-03-01', 1 + (i % 4)
FROM n;
```

### MySQL

Ejecutar en una sola sesión del cliente (`mysql -u root -p academico`). El límite de recursión por defecto es 1000, por eso se eleva primero:

```sql
SET SESSION cte_max_recursion_depth = 50000;
INSERT INTO estudiantes (id, matricula, nombres, apellidos, email, telefono, fecha_nacimiento, fecha_ingreso, carrera_id)
WITH RECURSIVE n (i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 50000)
SELECT 100000 + i, CONCAT('STR-', LPAD(i, 6, '0')), CONCAT('Nombre', i), CONCAT('Apellido', i),
       CONCAT('stress', i, '@example.test'), NULL, '2000-01-01', '2020-03-01', 1 + (i % 4)
FROM n;
```

### PostgreSQL

```sql
INSERT INTO academico.estudiantes (id, matricula, nombres, apellidos, email, telefono, fecha_nacimiento, fecha_ingreso, carrera_id)
SELECT 100000 + i, 'STR-' || lpad(i::text, 6, '0'), 'Nombre' || i, 'Apellido' || i,
       'stress' || i || '@example.test', NULL, DATE '2000-01-01', DATE '2020-03-01', 1 + (i % 4)
FROM generate_series(1, 50000) AS g(i);

ANALYZE academico.estudiantes;
```

La columna `id` es una identidad `BY DEFAULT`, por lo que acepta identificadores explícitos; la secuencia no avanza con ellos.

### Limpieza (todos los motores)

```sql
DELETE FROM estudiantes WHERE matricula LIKE 'STR-%';
```

En PostgreSQL, usar `academico.estudiantes`. Para volver exactamente al estado inicial, vuelve a cargar el seed.

## 4. Respaldos y restauración

Convenciones de nombre: usa extensiones que `.gitignore` ya excluye (`*.db`, `*.sql.bak`, `*.dump`). Una extensión `.sql` simple **no** está ignorada.

### SQLite

`.backup` hace una copia consistente aunque la base esté en uso, a diferencia de copiar el archivo con `cp`.

```bash
sqlite3 academico.db ".backup 'respaldo-academico.db'"
sqlite3 respaldo-academico.db "PRAGMA integrity_check;"      # debe responder: ok

# Restaurar sobre una base nueva o existente
sqlite3 academico.db ".restore 'respaldo-academico.db'"
```

### MySQL

```bash
mysqldump -u root -p --single-transaction --routines --databases academico > respaldo-academico.sql.bak

# Restaurar (el volcado incluye CREATE DATABASE y USE)
mysql -u root -p < respaldo-academico.sql.bak
```

`--single-transaction` da una copia consistente de tablas `InnoDB` sin bloquear escrituras.

### PostgreSQL

Formato personalizado (`-Fc`), que permite restaurar de forma selectiva:

```bash
pg_dump -U postgres -d academico -Fc -f respaldo-academico.dump

# Restaurar en una base nueva
createdb -U postgres academico_restaurada
pg_restore -U postgres -d academico_restaurada respaldo-academico.dump

# Restaurar sobre la misma base, reemplazando objetos existentes
pg_restore -U postgres -d academico --clean --if-exists respaldo-academico.dump
```

### Configuración de la aplicación

`docs/persistencia.md` describe cómo respaldar el directorio de configuración de ChuspaDB con `cp -r`. Ese directorio contiene `conexiones.json`, que **guarda las contraseñas de conexión sin cifrar** (ver `security/revisiones/credenciales-y-conexiones.md`). Trata ese respaldo como un secreto y aplica las advertencias de la sección siguiente.

### Verificar siempre

Un respaldo no probado no es un respaldo. Restáuralo en una base de pruebas y compara el número de filas de las tablas principales con el original.

## 5. Advertencias de seguridad

- **No subas archivos `.db` reales al repositorio.** `.gitignore` ya excluye `*.db`, `*.sqlite` y `*.sqlite3`, pero ese archivo no protege contra el uso de `git add -f`.
- **`*.sql` no está ignorado.** Un volcado con datos reales guardado como `respaldo.sql` se subiría con un `git add .`. Usa `.sql.bak` o `.dump`, y mantén los respaldos fuera de la carpeta del repositorio.
- **Los respaldos contienen los mismos datos que la base.** Guárdalos cifrados o en un almacenamiento con acceso restringido, y no los compartas por correo ni por mensajería.
- **No guardes contraseñas en scripts, historiales de shell ni en `.pgpass` o `.my.cnf` compartidos.** Usa el prompt (`-p`, `-W`) o variables de entorno de tu sesión.
- **Los seeds borran tablas** (`DROP TABLE IF EXISTS`). Nunca los cargues contra una base de producción ni contra una con datos que quieras conservar.
- **No uses datos reales para pruebas de carga.** Las filas de la sección 3 son sintéticas a propósito.
- **Antes de hacer commit**, revisa lo que vas a subir: `git status` y `git diff --cached --stat`. Para comprobar que un archivo queda ignorado: `git check-ignore -v respaldo-academico.db`.

## 6. Estado de verificación

| Motor | Seed | Carga de 50 000 filas | Backup y restore |
|-------|------|----------------------|------------------|
| SQLite 3.45.1 | Ejecutado (dos veces, idempotente) | Ejecutado | Ejecutado (`.backup`, `.restore`, `integrity_check`) |
| MySQL 8 | No ejecutado | No ejecutado | No ejecutado |
| PostgreSQL 16 | No ejecutado | No ejecutado | No ejecutado |

Los comandos de MySQL y PostgreSQL siguen la documentación oficial de `mysqldump`, `pg_dump` y `pg_restore` y las cabeceras de los propios seeds, pero no se probaron contra un servidor. Si encuentras un error al ejecutarlos, repórtalo en un issue.
