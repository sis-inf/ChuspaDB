-- ============================================================
-- Modelo dimensional academico
-- Issue: #1631
-- Esquema: estrella
--
-- Granularidad:
-- Una fila de hechos_inscripciones representa una inscripcion
-- de un estudiante a una materia en un periodo academico.
--
-- Dimensiones:
--   dim_tiempo
--   dim_carrera
--   dim_materia
--   dim_docente
--
-- Tabla de hechos:
--   hechos_inscripciones
--
-- El script utiliza las tablas transaccionales:
-- carreras, docentes, materias, estudiantes e inscripciones.
-- ============================================================

-- ------------------------------------------------------------
-- 1. Eliminar el modelo anterior, respetando las dependencias.
-- ------------------------------------------------------------

DROP TABLE IF EXISTS hechos_inscripciones;
DROP TABLE IF EXISTS dim_docente;
DROP TABLE IF EXISTS dim_materia;
DROP TABLE IF EXISTS dim_carrera;
DROP TABLE IF EXISTS dim_tiempo;

-- ------------------------------------------------------------
-- 2. Crear dimensiones.
-- ------------------------------------------------------------

CREATE TABLE dim_tiempo (
    tiempo_key INTEGER PRIMARY KEY,
    fecha DATE NOT NULL,
    anio INTEGER NOT NULL,
    mes INTEGER NOT NULL,
    trimestre INTEGER NOT NULL,
    periodo_academico VARCHAR(10) NOT NULL,
    gestion INTEGER NOT NULL,
    semestre_academico INTEGER NOT NULL,
    UNIQUE (fecha, periodo_academico)
);

CREATE TABLE dim_carrera (
    carrera_key INTEGER PRIMARY KEY,
    carrera_id_origen INTEGER NOT NULL UNIQUE,
    codigo VARCHAR(16) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    facultad VARCHAR(120) NOT NULL
);

CREATE TABLE dim_materia (
    materia_key INTEGER PRIMARY KEY,
    materia_id_origen INTEGER NOT NULL UNIQUE,
    sigla VARCHAR(16) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    creditos INTEGER NOT NULL,
    semestre INTEGER NOT NULL
);

CREATE TABLE dim_docente (
    docente_key INTEGER PRIMARY KEY,
    docente_id_origen INTEGER NOT NULL UNIQUE,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    grado_academico VARCHAR(40) NOT NULL
);

-- ------------------------------------------------------------
-- 3. Cargar dimensiones desde el esquema transaccional.
-- ------------------------------------------------------------

-- Tiempo: se conserva la fecha de inscripcion y el periodo
-- academico para permitir analisis por fecha y por gestion.
-- Se utiliza CAST a texto para admitir fechas DATE y TEXT.

INSERT INTO dim_tiempo (
    tiempo_key,
    fecha,
    anio,
    mes,
    trimestre,
    periodo_academico,
    gestion,
    semestre_academico
)
SELECT
    CAST(
        ROW_NUMBER() OVER (
            ORDER BY fecha_inscripcion, periodo
        ) AS INTEGER
    ),
    fecha_inscripcion,
    CAST(SUBSTR(CAST(fecha_inscripcion AS TEXT), 1, 4) AS INTEGER),
    CAST(SUBSTR(CAST(fecha_inscripcion AS TEXT), 6, 2) AS INTEGER),
    CASE
        WHEN CAST(SUBSTR(CAST(fecha_inscripcion AS TEXT), 6, 2) AS INTEGER)
             BETWEEN 1 AND 3 THEN 1
        WHEN CAST(SUBSTR(CAST(fecha_inscripcion AS TEXT), 6, 2) AS INTEGER)
             BETWEEN 4 AND 6 THEN 2
        WHEN CAST(SUBSTR(CAST(fecha_inscripcion AS TEXT), 6, 2) AS INTEGER)
             BETWEEN 7 AND 9 THEN 3
        ELSE 4
    END,
    periodo,
    CAST(SUBSTR(periodo, 1, 4) AS INTEGER),
    CAST(SUBSTR(periodo, 6, 1) AS INTEGER)
FROM (
    SELECT DISTINCT fecha_inscripcion, periodo
    FROM inscripciones
) fechas_periodos;

-- Carrera: una fila por carrera del sistema academico.

INSERT INTO dim_carrera (
    carrera_key,
    carrera_id_origen,
    codigo,
    nombre,
    facultad
)
SELECT
    CAST(ROW_NUMBER() OVER (ORDER BY id) AS INTEGER),
    id,
    codigo,
    nombre,
    facultad
FROM carreras;

-- Materia: se conservan los atributos descriptivos
-- necesarios para analizar las inscripciones por asignatura.

INSERT INTO dim_materia (
    materia_key,
    materia_id_origen,
    sigla,
    nombre,
    creditos,
    semestre
)
SELECT
    CAST(ROW_NUMBER() OVER (ORDER BY id) AS INTEGER),
    id,
    sigla,
    nombre,
    creditos,
    semestre
FROM materias;

-- Docente: la clave 0 representa materias sin docente asignado.
-- Los docentes reales reciben claves sustitutas desde 1.

INSERT INTO dim_docente (
    docente_key,
    docente_id_origen,
    nombres,
    apellidos,
    grado_academico
)
VALUES (
    0,
    0,
    'Sin docente',
    'Asignacion pendiente',
    'No disponible'
);

INSERT INTO dim_docente (
    docente_key,
    docente_id_origen,
    nombres,
    apellidos,
    grado_academico
)
SELECT
    CAST(ROW_NUMBER() OVER (ORDER BY id) AS INTEGER) + 1,
    id,
    nombres,
    apellidos,
    COALESCE(grado_academico, 'No registrado')
FROM docentes;

-- ------------------------------------------------------------
-- 4. Crear tabla de hechos.
-- ------------------------------------------------------------

CREATE TABLE hechos_inscripciones (
    hecho_key INTEGER PRIMARY KEY,
    inscripcion_id_origen INTEGER NOT NULL UNIQUE,
    estudiante_id_origen INTEGER NOT NULL,

    tiempo_key INTEGER NOT NULL,
    carrera_key INTEGER NOT NULL,
    materia_key INTEGER NOT NULL,
    docente_key INTEGER NOT NULL,

    nota_final NUMERIC(5,2),
    cantidad_inscripciones INTEGER NOT NULL,

    FOREIGN KEY (tiempo_key)
        REFERENCES dim_tiempo (tiempo_key),

    FOREIGN KEY (carrera_key)
        REFERENCES dim_carrera (carrera_key),

    FOREIGN KEY (materia_key)
        REFERENCES dim_materia (materia_key),

    FOREIGN KEY (docente_key)
        REFERENCES dim_docente (docente_key)
);

-- ------------------------------------------------------------
-- 5. Cargar hechos desde las tablas transaccionales.
-- ------------------------------------------------------------

INSERT INTO hechos_inscripciones (
    hecho_key,
    inscripcion_id_origen,
    estudiante_id_origen,
    tiempo_key,
    carrera_key,
    materia_key,
    docente_key,
    nota_final,
    cantidad_inscripciones
)
SELECT
    CAST(
        ROW_NUMBER() OVER (ORDER BY i.id) AS INTEGER
    ),
    i.id,
    i.estudiante_id,
    dt.tiempo_key,
    dc.carrera_key,
    dm.materia_key,
    COALESCE(dd.docente_key, 0),
    i.nota_final,
    1
FROM inscripciones i
JOIN estudiantes e
    ON e.id = i.estudiante_id
JOIN materias m
    ON m.id = i.materia_id
JOIN dim_tiempo dt
    ON dt.fecha = i.fecha_inscripcion
   AND dt.periodo_academico = i.periodo
JOIN dim_carrera dc
    ON dc.carrera_id_origen = e.carrera_id
JOIN dim_materia dm
    ON dm.materia_id_origen = m.id
LEFT JOIN dim_docente dd
    ON dd.docente_id_origen = m.docente_id;

-- ============================================================
-- 6. Consultas OLAP de ejemplo.
-- ============================================================

-- OLAP 1: total de inscripciones por gestion y periodo.
-- Permite analizar la evolucion de la demanda academica.

SELECT
    dt.gestion,
    dt.periodo_academico,
    SUM(he.cantidad_inscripciones) AS total_inscripciones
FROM hechos_inscripciones he
JOIN dim_tiempo dt
    ON dt.tiempo_key = he.tiempo_key
GROUP BY
    dt.gestion,
    dt.periodo_academico
ORDER BY
    dt.gestion,
    dt.periodo_academico;

-- OLAP 2: inscripciones por carrera y periodo academico.
-- Permite comparar la demanda entre carreras.

SELECT
    dc.codigo AS codigo_carrera,
    dc.nombre AS carrera,
    dt.periodo_academico,
    SUM(he.cantidad_inscripciones) AS total_inscripciones
FROM hechos_inscripciones he
JOIN dim_carrera dc
    ON dc.carrera_key = he.carrera_key
JOIN dim_tiempo dt
    ON dt.tiempo_key = he.tiempo_key
GROUP BY
    dc.codigo,
    dc.nombre,
    dt.periodo_academico
ORDER BY
    dc.nombre,
    dt.periodo_academico;

-- OLAP 3: promedio de notas por carrera y periodo.
-- AVG ignora los valores NULL de las inscripciones pendientes.
-- COUNT(nota_final) cuenta solamente las notas registradas.

SELECT
    dc.nombre AS carrera,
    dt.periodo_academico,
    AVG(he.nota_final) AS promedio_nota,
    COUNT(he.nota_final) AS notas_registradas,
    SUM(he.cantidad_inscripciones) AS total_inscripciones
FROM hechos_inscripciones he
JOIN dim_carrera dc
    ON dc.carrera_key = he.carrera_key
JOIN dim_tiempo dt
    ON dt.tiempo_key = he.tiempo_key
GROUP BY
    dc.nombre,
    dt.periodo_academico
ORDER BY
    dc.nombre,
    dt.periodo_academico;

-- OLAP 4: distribucion de inscripciones por materia y semestre.
-- Permite identificar materias con mayor demanda academica.

SELECT
    dm.sigla,
    dm.nombre AS materia,
    dm.semestre,
    dm.creditos,
    SUM(he.cantidad_inscripciones) AS total_inscripciones
FROM hechos_inscripciones he
JOIN dim_materia dm
    ON dm.materia_key = he.materia_key
GROUP BY
    dm.sigla,
    dm.nombre,
    dm.semestre,
    dm.creditos
ORDER BY
    dm.semestre,
    total_inscripciones DESC;

-- OLAP 5: rendimiento por docente y carrera.
-- Incluye el miembro especial "Sin docente" cuando corresponde.
-- Las notas NULL no intervienen en el promedio.

SELECT
    dd.nombres,
    dd.apellidos,
    dd.grado_academico,
    dc.nombre AS carrera,
    AVG(he.nota_final) AS promedio_nota,
    COUNT(he.nota_final) AS notas_registradas,
    SUM(he.cantidad_inscripciones) AS total_inscripciones
FROM hechos_inscripciones he
JOIN dim_docente dd
    ON dd.docente_key = he.docente_key
JOIN dim_carrera dc
    ON dc.carrera_key = he.carrera_key
GROUP BY
    dd.nombres,
    dd.apellidos,
    dd.grado_academico,
    dc.nombre
ORDER BY
    dd.apellidos,
    dc.nombre;

-- ============================================================
-- Fin del modelo dimensional academico.
-- ============================================================
