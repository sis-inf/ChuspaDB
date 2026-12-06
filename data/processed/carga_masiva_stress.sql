-- =====================================================================
-- carga_masiva_stress.sql
-- Generador de 50 000 filas para pruebas de carga (issue #1587)
--
-- Uso: ejecutar SOLO el bloque del motor que corresponda.
-- No se guardan datos en Git: las filas se generan al ejecutar.
--
-- Tabla destino: stress_ventas (se recrea en cada ejecución)
--   id, fecha, categoria, monto, cliente, observacion (NULL ~10 %)
-- =====================================================================


-- =====================================================================
-- BLOQUE 1: SQLite
-- Tiempo esperado aproximado: 0.1 - 0.5 s
-- =====================================================================
-- (SQLite limita la recursión por defecto a muchas filas; WITH RECURSIVE
--  no necesita ajustes para 50 000.)

BEGIN TRANSACTION;

DROP TABLE IF EXISTS stress_ventas;
CREATE TABLE stress_ventas (
    id          INTEGER PRIMARY KEY,
    fecha       TEXT    NOT NULL,
    categoria   TEXT    NOT NULL,
    monto       REAL,
    cliente     TEXT    NOT NULL,
    observacion TEXT
);

WITH RECURSIVE seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 50000
)
INSERT INTO stress_ventas (id, fecha, categoria, monto, cliente, observacion)
SELECT
    n,
    date('2024-01-01', '+' || (n % 730) || ' days'),
    CASE n % 5
        WHEN 0 THEN 'Alimentos'
        WHEN 1 THEN 'Bebidas'
        WHEN 2 THEN 'Limpieza'
        WHEN 3 THEN 'Electronica'
        ELSE 'Papeleria'
    END,
    CASE WHEN n % 20 = 0 THEN NULL                       -- ~5 % montos NULL
         ELSE round(5 + (abs(random()) % 99500) / 100.0, 2) END,
    'Cliente ' || printf('%05d', (n * 7) % 5000),
    CASE WHEN n % 10 = 0 THEN NULL                       -- ~10 % NULL
         ELSE 'Venta de prueba #' || n END
FROM seq;

COMMIT;

-- Verificación (esperado: 50000)
SELECT COUNT(*) AS total_filas,
       SUM(monto IS NULL) AS montos_null,
       SUM(observacion IS NULL) AS obs_null
FROM stress_ventas;


-- =====================================================================
-- BLOQUE 2: PostgreSQL
-- Tiempo esperado aproximado: 0.5 - 1.5 s (medido: ~0.9 s en PostgreSQL 16)
-- =====================================================================

BEGIN;

DROP TABLE IF EXISTS stress_ventas;
CREATE TABLE stress_ventas (
    id          INTEGER PRIMARY KEY,
    fecha       DATE    NOT NULL,
    categoria   VARCHAR(30) NOT NULL,
    monto       NUMERIC(10,2),
    cliente     VARCHAR(30) NOT NULL,
    observacion VARCHAR(60)
);

WITH RECURSIVE seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 50000
)
INSERT INTO stress_ventas (id, fecha, categoria, monto, cliente, observacion)
SELECT
    n,
    DATE '2024-01-01' + (n % 730),
    (ARRAY['Alimentos','Bebidas','Limpieza','Electronica','Papeleria'])[(n % 5) + 1],
    CASE WHEN n % 20 = 0 THEN NULL
         ELSE round((5 + random() * 995)::numeric, 2) END,
    'Cliente ' || lpad(((n * 7) % 5000)::text, 5, '0'),
    CASE WHEN n % 10 = 0 THEN NULL
         ELSE 'Venta de prueba #' || n END
FROM seq;

COMMIT;

-- Verificación (esperado: 50000)
SELECT COUNT(*) AS total_filas,
       COUNT(*) FILTER (WHERE monto IS NULL) AS montos_null,
       COUNT(*) FILTER (WHERE observacion IS NULL) AS obs_null
FROM stress_ventas;


-- =====================================================================
-- BLOQUE 3: MySQL 8.0+ (WITH RECURSIVE requiere 8.0 o superior)
-- Tiempo esperado aproximado: 1 - 5 s (medido: ~3 s en MySQL 8.0, en Docker)
-- =====================================================================
-- Por defecto cte_max_recursion_depth = 1000; se sube solo en la sesión.
-- DROP/CREATE hacen commit implícito en MySQL, por eso van antes de la
-- transacción: el INSERT masivo sí queda dentro de ella.

SET SESSION cte_max_recursion_depth = 50000;

DROP TABLE IF EXISTS stress_ventas;
CREATE TABLE stress_ventas (
    id          INT PRIMARY KEY,
    fecha       DATE NOT NULL,
    categoria   VARCHAR(30) NOT NULL,
    monto       DECIMAL(10,2),
    cliente     VARCHAR(30) NOT NULL,
    observacion VARCHAR(60)
) ENGINE=InnoDB;

START TRANSACTION;

INSERT INTO stress_ventas (id, fecha, categoria, monto, cliente, observacion)
WITH RECURSIVE seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 50000
)
SELECT
    n,
    DATE_ADD('2024-01-01', INTERVAL (n % 730) DAY),
    ELT((n % 5) + 1, 'Alimentos','Bebidas','Limpieza','Electronica','Papeleria'),
    IF(n % 20 = 0, NULL, ROUND(5 + RAND() * 995, 2)),
    CONCAT('Cliente ', LPAD((n * 7) % 5000, 5, '0')),
    IF(n % 10 = 0, NULL, CONCAT('Venta de prueba #', n))
FROM seq;

COMMIT;

-- Verificación (esperado: 50000)
SELECT COUNT(*) AS total_filas,
       SUM(monto IS NULL) AS montos_null,
       SUM(observacion IS NULL) AS obs_null
FROM stress_ventas;
