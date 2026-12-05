-- =============================================================================
-- Catálogo de consultas DBA de diagnóstico por motor (ChuspaDB)
-- =============================================================================
--
-- Contenido: Sección 1 (SQLite), Sección 2 (MySQL 8) y Sección 3 (PostgreSQL 16).
-- Cada sección cubre: indicadores del plan de ejecución, tamaño de tablas e
-- índices, índices, llaves foráneas, y sesiones o integridad según el motor.
--
-- Solo lectura
--   Ninguna consulta modifica datos ni esquema. Se excluyen a propósito
--   ANALYZE, VACUUM, REINDEX, EXPLAIN ANALYZE, CHECK TABLE y funciones con
--   efectos (pg_terminate_backend, pg_cancel_backend, SLEEP, GET_LOCK).
--
-- Datos de ejemplo
--   Los ejemplos usan las tablas del seed académico (data/raw/seed_*_academico.sql).
--   En PostgreSQL el esquema es academico: cambia el literal si usas otro.
--
-- Cómo ejecutarlas
--   Copia UNA consulta por vez (con sus comentarios) en el editor de ChuspaDB.
--   No pegues una sección entera: varias sentencias en un mismo envío se
--   rechazan o solo ejecutan la primera, según el driver.
--
-- Compatibilidad con el editor de ChuspaDB
--   El editor muestra filas solo si la sentencia empieza por SELECT (después de
--   comentarios --). EXPLAIN, PRAGMA y SHOW se ejecutan con executeUpdate y no
--   devuelven filas. Por eso todas las consultas activas de este catálogo
--   empiezan por SELECT. El plan de ejecución se cubre con consultas SELECT
--   sobre el catálogo del motor (uso de índices, selectividad, tipo de
--   escaneo). La sentencia EXPLAIN equivalente aparece solo como comentario de
--   referencia para quien use sqlite3, mysql o psql.
--   Evita comentarios de bloque al inicio de una consulta: el editor no los
--   reconoce al clasificar la sentencia.
-- =============================================================================


-- =============================================================================
-- SECCION 1 - SQLITE
-- Probado con SQLite 3.45. Las funciones pragma_*() devuelven filas desde un SELECT.
-- =============================================================================

-- S1. Columnas indexadas por tabla (apoyo al plan de ejecución)
-- Qué mide: qué columnas de cada tabla tienen índice y en qué posición.
-- Cómo leerlo: un filtro o JOIN sobre una columna que no aparece aquí se
--              resolverá con SCAN (recorrido completo) en lugar de SEARCH.
-- Referencia en cliente nativo sqlite3: EXPLAIN QUERY PLAN seguido de la consulta
SELECT m.name AS tabla,
       il.name AS indice,
       ii.seqno AS posicion,
       ii.name AS columna
FROM sqlite_master AS m
JOIN pragma_index_list(m.name) AS il
JOIN pragma_index_info(il.name) AS ii
WHERE m.type = 'table' AND m.name NOT LIKE 'sqlite_%'
ORDER BY m.name, il.name, ii.seqno;

-- S2. Tamaño total de la base de datos
-- Qué mide: páginas, tamaño de página, bytes totales y páginas libres.
-- Cómo leerlo: muchas páginas libres indican espacio recuperable con VACUUM
--              (que este catálogo no ejecuta).
SELECT page_count * page_size AS bytes_totales,
       ROUND(page_count * page_size / 1048576.0, 2) AS mb_totales,
       page_size,
       page_count,
       freelist_count AS paginas_libres
FROM pragma_page_count(), pragma_page_size(), pragma_freelist_count();

-- S3. Tamaño por tabla e índice
-- Qué mide: páginas y KB que ocupa cada tabla o índice.
-- Cómo leerlo: ordenado de mayor a menor. Requiere que el driver incluya la
--              tabla virtual dbstat; si no, responde "no such table: dbstat".
SELECT name AS objeto,
       COUNT(*) AS paginas,
       ROUND(SUM(pgsize) / 1024.0, 1) AS kb
FROM dbstat
GROUP BY name
ORDER BY SUM(pgsize) DESC;

-- S4. Índices por tabla
-- Qué mide: los índices de cada tabla y su origen (c = CREATE INDEX,
--           u = UNIQUE, pk = PRIMARY KEY).
-- Cómo leerlo: una tabla sin índices propios solo se recorre con SCAN.
SELECT m.name AS tabla,
       il.name AS indice,
       il."unique" AS es_unico,
       il.origin AS origen,
       il.partial AS parcial
FROM sqlite_master AS m
JOIN pragma_index_list(m.name) AS il
WHERE m.type = 'table' AND m.name NOT LIKE 'sqlite_%'
ORDER BY m.name, il.name;

-- S5. Llaves foráneas declaradas
-- Qué mide: relaciones hija -> padre y sus acciones ON UPDATE / ON DELETE.
-- Cómo leerlo: la columna hija de una llave foránea debería tener un índice (S4).
SELECT m.name AS tabla_hija,
       fk."from" AS columna,
       fk."table" AS tabla_padre,
       fk."to" AS columna_padre,
       fk.on_update,
       fk.on_delete
FROM sqlite_master AS m
JOIN pragma_foreign_key_list(m.name) AS fk
WHERE m.type = 'table'
ORDER BY m.name, fk.id;

-- S6. Integridad de la base de datos
-- Qué mide: revisa la estructura del archivo (páginas, índices, orden).
-- Cómo leerlo: una sola fila con el valor ok indica que no hay problemas.
-- Nota: es de solo lectura, pero en bases grandes puede tardar.
SELECT * FROM pragma_integrity_check;

-- S7. Filas que violan llaves foráneas
-- Qué mide: filas hijas cuyo padre no existe.
-- Cómo leerlo: sin filas significa que no hay violaciones.
SELECT * FROM pragma_foreign_key_check;


-- =============================================================================
-- SECCION 2 - MYSQL
-- Pensadas para MySQL 8. Usan la base de datos activa de la conexión.
-- =============================================================================

-- M1. Selectividad de índices (apoyo al plan de ejecución)
-- Qué mide: cardinalidad del primer campo de cada índice frente a las filas
--           estimadas de la tabla.
-- Cómo leerlo: selectividad cercana a 1 indica un índice muy útil para el
--              optimizador. Cercana a 0, el optimizador tiende a ignorarlo.
-- Referencia en cliente nativo mysql: EXPLAIN seguido de la consulta
SELECT s.table_name AS tabla,
       s.index_name AS indice,
       s.column_name AS columna,
       s.cardinality,
       t.table_rows AS filas_estimadas,
       ROUND(s.cardinality / NULLIF(t.table_rows, 0), 4) AS selectividad
FROM information_schema.statistics AS s
JOIN information_schema.tables AS t
  ON t.table_schema = s.table_schema
 AND t.table_name = s.table_name
WHERE s.table_schema = DATABASE() AND s.seq_in_index = 1
ORDER BY selectividad;

-- M2. Tamaño de tablas e índices
-- Qué mide: filas estimadas y espacio de datos e índices en MB.
-- Cómo leerlo: table_rows es una estimación de InnoDB, no un conteo exacto.
SELECT table_name AS tabla,
       table_rows AS filas_estimadas,
       ROUND(data_length / 1048576, 2) AS datos_mb,
       ROUND(index_length / 1048576, 2) AS indices_mb,
       ROUND((data_length + index_length) / 1048576, 2) AS total_mb
FROM information_schema.tables
WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
ORDER BY (data_length + index_length) DESC;

-- M3. Índices por tabla
-- Qué mide: columnas de cada índice, su orden y su cardinalidad estimada.
-- Cómo leerlo: cardinalidad baja respecto al número de filas indica poca
--              selectividad del índice.
SELECT table_name AS tabla,
       index_name AS indice,
       non_unique,
       seq_in_index,
       column_name AS columna,
       cardinality,
       index_type
FROM information_schema.statistics
WHERE table_schema = DATABASE()
ORDER BY table_name, index_name, seq_in_index;

-- M4. Llaves foráneas
-- Qué mide: relaciones hija -> padre y sus reglas de actualización y borrado.
-- Cómo leerlo: cada columna hija debería aparecer indexada en M3.
SELECT kcu.table_name AS tabla_hija,
       kcu.column_name AS columna,
       kcu.constraint_name AS restriccion,
       kcu.referenced_table_name AS tabla_padre,
       kcu.referenced_column_name AS columna_padre,
       rc.update_rule,
       rc.delete_rule
FROM information_schema.key_column_usage AS kcu
JOIN information_schema.referential_constraints AS rc
  ON rc.constraint_schema = kcu.constraint_schema
 AND rc.constraint_name = kcu.constraint_name
WHERE kcu.table_schema = DATABASE()
  AND kcu.referenced_table_name IS NOT NULL
ORDER BY kcu.table_name, kcu.constraint_name, kcu.ordinal_position;

-- M5. Sesiones activas
-- Qué mide: conexiones abiertas, qué ejecutan y desde cuándo (en segundos).
-- Cómo leerlo: command = Sleep es una conexión inactiva; un time alto con
--              state activo sugiere una consulta lenta o bloqueada.
-- Nota: sin el privilegio PROCESS solo se ven las sesiones propias.
SELECT id,
       user AS usuario,
       host,
       db AS base,
       command AS comando,
       time AS segundos,
       state AS estado,
       LEFT(info, 120) AS consulta
FROM information_schema.processlist
ORDER BY time DESC;

-- M6. Tablas sin clave primaria
-- Qué mide: tablas base de la base activa que no declaran PRIMARY KEY.
-- Cómo leerlo: sin filas es lo esperado; una tabla listada puede causar
--              problemas de replicación y de rendimiento en InnoDB.
SELECT t.table_name AS tabla_sin_clave_primaria
FROM information_schema.tables AS t
LEFT JOIN information_schema.table_constraints AS c
  ON c.table_schema = t.table_schema
 AND c.table_name = t.table_name
 AND c.constraint_type = 'PRIMARY KEY'
WHERE t.table_schema = DATABASE()
  AND t.table_type = 'BASE TABLE'
  AND c.constraint_name IS NULL;

-- M7. Versión y parámetros clave del servidor
-- Qué mide: versión, memoria del buffer pool de InnoDB, límite de conexiones
--           y modo SQL.
-- Cómo leerlo: referencia rápida antes de comparar rendimiento entre servidores.
SELECT @@version AS version,
       @@version_comment AS distribucion,
       ROUND(@@innodb_buffer_pool_size / 1048576) AS buffer_pool_mb,
       @@max_connections AS max_conexiones,
       @@sql_mode AS sql_mode;


-- =============================================================================
-- SECCION 3 - POSTGRESQL
-- Pensadas para PostgreSQL 16. Los ejemplos usan el esquema academico.
-- =============================================================================

-- P1. Escaneos secuenciales frente a escaneos por índice (apoyo al plan)
-- Qué mide: cuántas veces se recorrió cada tabla completa (seq_scan) frente
--           a cuántas se usó un índice (idx_scan).
-- Cómo leerlo: mucho seq_scan sobre una tabla grande sugiere que falta un
--              índice. pct_uso_indice bajo refuerza esa sospecha.
-- Referencia en cliente nativo psql: EXPLAIN seguido de la consulta
SELECT relname AS tabla,
       seq_scan,
       seq_tup_read,
       idx_scan,
       ROUND(100.0 * idx_scan / NULLIF(seq_scan + idx_scan, 0), 1) AS pct_uso_indice,
       n_live_tup AS filas_vivas
FROM pg_stat_user_tables
WHERE schemaname = 'academico'
ORDER BY seq_scan DESC;

-- P2. Tamaño de tablas e índices
-- Qué mide: filas estimadas y espacio de datos, índices y total.
-- Cómo leerlo: reltuples es una estimación que mantienen VACUUM y ANALYZE.
SELECT c.relname AS tabla,
       c.reltuples::bigint AS filas_estimadas,
       pg_size_pretty(pg_relation_size(c.oid)) AS datos,
       pg_size_pretty(pg_indexes_size(c.oid)) AS indices,
       pg_size_pretty(pg_total_relation_size(c.oid)) AS total
FROM pg_class AS c
JOIN pg_namespace AS n ON n.oid = c.relnamespace
WHERE n.nspname = 'academico' AND c.relkind = 'r'
ORDER BY pg_total_relation_size(c.oid) DESC;

-- P3. Índices por tabla
-- Qué mide: definición completa de cada índice del esquema.
-- Cómo leerlo: busca columnas de llaves foráneas o de filtros frecuentes
--              que no aparezcan en ningún índice.
SELECT schemaname AS esquema,
       tablename AS tabla,
       indexname AS indice,
       indexdef AS definicion
FROM pg_indexes
WHERE schemaname = 'academico'
ORDER BY tablename, indexname;

-- P4. Llaves foráneas
-- Qué mide: relaciones hija -> padre con su definición completa.
-- Cómo leerlo: la columna hija de cada llave debería estar indexada (P3).
SELECT conrelid::regclass AS tabla_hija,
       conname AS restriccion,
       confrelid::regclass AS tabla_padre,
       pg_get_constraintdef(oid) AS definicion
FROM pg_constraint
WHERE contype = 'f'
  AND connamespace = 'academico'::regnamespace
ORDER BY conrelid::regclass::text, conname;

-- P5. Sesiones activas de la base actual
-- Qué mide: conexiones, estado, tipo de espera y cuánto lleva ejecutándose cada una.
-- Cómo leerlo: state = idle in transaction durante mucho tiempo retiene bloqueos.
-- Nota: sin privilegios de superusuario o pg_read_all_stats, el texto de la
--       consulta de otras sesiones aparece vacío.
SELECT pid,
       usename AS usuario,
       application_name AS aplicacion,
       state AS estado,
       wait_event_type AS tipo_espera,
       now() - query_start AS duracion,
       LEFT(query, 120) AS consulta
FROM pg_stat_activity
WHERE datname = current_database()
  AND pid <> pg_backend_pid()
ORDER BY query_start;

-- P6. Bloqueos en espera
-- Qué mide: sesiones que esperan un bloqueo que aún no se les concede.
-- Cómo leerlo: sin filas significa que ninguna sesión está bloqueada.
SELECT l.pid,
       a.usename AS usuario,
       l.locktype AS tipo,
       l.mode AS modo,
       l.relation::regclass AS objeto,
       now() - a.query_start AS espera,
       LEFT(a.query, 120) AS consulta
FROM pg_locks AS l
JOIN pg_stat_activity AS a ON a.pid = l.pid
WHERE NOT l.granted
ORDER BY a.query_start;

-- P7. Índices que nunca se usaron
-- Qué mide: índices del esquema sin ningún escaneo desde el último reinicio
--           de las estadísticas.
-- Cómo leerlo: son candidatos a revisión, pero los índices de clave primaria
--              o UNIQUE pueden mostrar 0 usos y aun así ser necesarios.
SELECT schemaname AS esquema,
       relname AS tabla,
       indexrelname AS indice,
       idx_scan AS usos,
       pg_size_pretty(pg_relation_size(indexrelid)) AS tamano
FROM pg_stat_user_indexes
WHERE schemaname = 'academico' AND idx_scan = 0
ORDER BY pg_relation_size(indexrelid) DESC;

-- P8. Filas muertas y mantenimiento automático
-- Qué mide: filas vivas y muertas por tabla, y el último autovacuum y autoanalyze.
-- Cómo leerlo: muchas filas muertas respecto a las vivas indican que el
--              mantenimiento no se mantiene al ritmo de las escrituras.
SELECT relname AS tabla,
       n_live_tup AS filas_vivas,
       n_dead_tup AS filas_muertas,
       last_autovacuum,
       last_autoanalyze
FROM pg_stat_user_tables
WHERE schemaname = 'academico'
ORDER BY n_dead_tup DESC;
