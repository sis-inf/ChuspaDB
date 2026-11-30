-- Esquema académico de prueba para SQLite (ChuspaDB)
--
-- Genera la base de datos desde la raíz del repositorio con:
--   sqlite3 academico.db < data/raw/seed_sqlite_academico.sql
--
-- El script es idempotente: se puede volver a ejecutar sobre la misma base
-- de datos sin errores, porque elimina la vista y las tablas antes de crearlas.

PRAGMA foreign_keys = ON;

DROP VIEW IF EXISTS vista_inscripciones_detalle;

DROP TABLE IF EXISTS inscripciones;
DROP TABLE IF EXISTS materias;
DROP TABLE IF EXISTS estudiantes;
DROP TABLE IF EXISTS docentes;
DROP TABLE IF EXISTS carreras;

CREATE TABLE carreras (
    id INTEGER PRIMARY KEY,
    codigo TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    facultad TEXT NOT NULL,
    anios_duracion INTEGER NOT NULL,
    fecha_creacion TEXT NOT NULL
);

CREATE TABLE docentes (
    id INTEGER PRIMARY KEY,
    nombres TEXT NOT NULL,
    apellidos TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    grado_academico TEXT,
    fecha_contratacion TEXT NOT NULL
);

CREATE TABLE estudiantes (
    id INTEGER PRIMARY KEY,
    matricula TEXT NOT NULL UNIQUE,
    nombres TEXT NOT NULL,
    apellidos TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    telefono TEXT,
    fecha_nacimiento TEXT NOT NULL,
    fecha_ingreso TEXT NOT NULL,
    carrera_id INTEGER NOT NULL,
    FOREIGN KEY (carrera_id) REFERENCES carreras (id)
);

CREATE TABLE materias (
    id INTEGER PRIMARY KEY,
    sigla TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    creditos INTEGER NOT NULL,
    semestre INTEGER NOT NULL,
    carrera_id INTEGER NOT NULL,
    docente_id INTEGER,
    FOREIGN KEY (carrera_id) REFERENCES carreras (id),
    FOREIGN KEY (docente_id) REFERENCES docentes (id)
);

CREATE TABLE inscripciones (
    id INTEGER PRIMARY KEY,
    estudiante_id INTEGER NOT NULL,
    materia_id INTEGER NOT NULL,
    periodo TEXT NOT NULL,
    fecha_inscripcion TEXT NOT NULL,
    nota_final REAL,
    FOREIGN KEY (estudiante_id) REFERENCES estudiantes (id),
    FOREIGN KEY (materia_id) REFERENCES materias (id),
    UNIQUE (estudiante_id, materia_id, periodo)
);

CREATE INDEX idx_estudiantes_carrera ON estudiantes (carrera_id);
CREATE INDEX idx_estudiantes_apellidos ON estudiantes (apellidos);
CREATE INDEX idx_materias_carrera ON materias (carrera_id);
CREATE INDEX idx_materias_docente ON materias (docente_id);
CREATE INDEX idx_inscripciones_estudiante ON inscripciones (estudiante_id);
CREATE INDEX idx_inscripciones_materia ON inscripciones (materia_id);
CREATE INDEX idx_inscripciones_periodo ON inscripciones (periodo);

INSERT INTO carreras (id, codigo, nombre, facultad, anios_duracion, fecha_creacion) VALUES
(1, 'ING-SIS', 'Ingeniería de Sistemas', 'Facultad de Ingeniería', 5, '1998-03-02'),
(2, 'ING-IND', 'Ingeniería Industrial', 'Facultad de Ingeniería', 5, '1995-08-14'),
(3, 'MAT-APL', 'Matemática Aplicada', 'Facultad de Ciencias Puras', 4, '2003-01-20'),
(4, 'CON-AUD', 'Contaduría y Auditoría', 'Facultad de Ciencias Económicas', 4, '1991-07-09');

-- grado_academico queda NULL en los docentes cuyo título todavía no fue registrado.
INSERT INTO docentes (id, nombres, apellidos, email, grado_academico, fecha_contratacion) VALUES
(1, 'María Elena', 'Quispe Terán', 'maria.quispe@example.edu.bo', 'Doctorado', '2012-02-13'),
(2, 'José Andrés', 'Núñez Pacheco', 'jose.nunez@example.edu.bo', 'Maestría', '2015-08-03'),
(3, 'Verónica', 'Gutiérrez Ríos', 'veronica.gutierrez@example.edu.bo', NULL, '2021-02-15'),
(4, 'Ramiro', 'Céspedes Villarroel', 'ramiro.cespedes@example.edu.bo', 'Maestría', '2009-03-09'),
(5, 'Lucía', 'Mamani Choque', 'lucia.mamani@example.edu.bo', NULL, '2024-02-19');

-- telefono queda NULL en los estudiantes que no declararon número de contacto.
INSERT INTO estudiantes (id, matricula, nombres, apellidos, email, telefono, fecha_nacimiento, fecha_ingreso, carrera_id) VALUES
(1, '201900145', 'Ana Sofía', 'Rodríguez Peña', 'ana.rodriguez@example.edu.bo', '+591 70011223', '2001-04-17', '2019-02-11', 1),
(2, '202000231', 'Juan Pablo', 'Céspedes Álvarez', 'juan.cespedes@example.edu.bo', NULL, '2002-11-05', '2020-02-10', 1),
(3, '202100412', 'Camila', 'Fernández Ibáñez', 'camila.fernandez@example.edu.bo', '+591 71234567', '2003-01-29', '2021-02-08', 2),
(4, '202100533', 'Diego Armando', 'Villca Gutiérrez', 'diego.villca@example.edu.bo', NULL, '2002-06-30', '2021-08-02', 3),
(5, '202200128', 'Valentina', 'Mendoza Aramayo', 'valentina.mendoza@example.edu.bo', '+591 68899001', '2004-09-12', '2022-02-14', 1),
(6, '202200347', 'Sebastián', 'Ortiz Calderón', 'sebastian.ortiz@example.edu.bo', '+591 72345678', '2003-12-03', '2022-02-14', 4),
(7, '202300219', 'Luciana', 'Choquehuanca Rojas', 'luciana.choquehuanca@example.edu.bo', NULL, '2005-02-21', '2023-02-13', 2),
(8, '202300455', 'Mateo', 'Salazar Bejarano', 'mateo.salazar@example.edu.bo', '+591 79900112', '2004-07-08', '2023-08-07', 1);

-- docente_id queda NULL en las materias sin docente asignado para el período.
INSERT INTO materias (id, sigla, nombre, creditos, semestre, carrera_id, docente_id) VALUES
(1, 'SIS-110', 'Introducción a la Programación', 5, 1, 1, 1),
(2, 'SIS-220', 'Estructuras de Datos', 5, 3, 1, 1),
(3, 'SIS-330', 'Bases de Datos', 4, 5, 1, 2),
(4, 'SIS-430', 'Ingeniería de Software', 4, 7, 1, NULL),
(5, 'MAT-150', 'Cálculo Diferencial', 5, 1, 3, 4),
(6, 'MAT-260', 'Matemática Discreta', 4, 3, 3, 4),
(7, 'IND-210', 'Investigación de Operaciones', 4, 4, 2, 3),
(8, 'IND-320', 'Gestión de la Producción', 3, 6, 2, NULL),
(9, 'CON-140', 'Contabilidad Básica', 4, 2, 4, 5);

-- nota_final queda NULL en las inscripciones del período en curso (2026-1).
INSERT INTO inscripciones (id, estudiante_id, materia_id, periodo, fecha_inscripcion, nota_final) VALUES
(1, 1, 1, '2019-1', '2019-02-18', 78.5),
(2, 1, 2, '2020-1', '2020-02-17', 85.0),
(3, 1, 3, '2021-1', '2021-02-15', 91.5),
(4, 1, 4, '2026-1', '2026-02-16', NULL),
(5, 2, 1, '2020-1', '2020-02-17', 64.0),
(6, 2, 2, '2021-1', '2021-02-15', 55.5),
(7, 2, 3, '2026-1', '2026-02-16', NULL),
(8, 3, 7, '2022-1', '2022-02-21', 88.0),
(9, 3, 8, '2026-1', '2026-02-16', NULL),
(10, 4, 5, '2021-2', '2021-08-09', 72.5),
(11, 4, 6, '2022-1', '2022-02-21', 69.0),
(12, 5, 1, '2022-1', '2022-02-21', 95.0),
(13, 5, 2, '2023-1', '2023-02-20', 90.5),
(14, 5, 3, '2026-1', '2026-02-16', NULL),
(15, 6, 9, '2022-1', '2022-02-21', 81.0),
(16, 7, 7, '2023-1', '2023-02-20', 59.5),
(17, 7, 8, '2026-1', '2026-02-16', NULL),
(18, 8, 1, '2023-2', '2023-08-14', 87.5),
(19, 8, 5, '2026-1', '2026-02-16', NULL),
(20, 8, 6, '2026-1', '2026-02-16', NULL);

-- Vista de inscripciones con los datos legibles de estudiante, materia,
-- carrera y docente. Las materias sin docente aparecen con docente NULL.
CREATE VIEW vista_inscripciones_detalle AS
SELECT
    i.id AS inscripcion_id,
    e.matricula,
    e.nombres || ' ' || e.apellidos AS estudiante,
    c.nombre AS carrera,
    m.sigla,
    m.nombre AS materia,
    m.creditos,
    d.nombres || ' ' || d.apellidos AS docente,
    i.periodo,
    i.fecha_inscripcion,
    i.nota_final
FROM inscripciones i
JOIN estudiantes e ON e.id = i.estudiante_id
JOIN materias m ON m.id = i.materia_id
JOIN carreras c ON c.id = e.carrera_id
LEFT JOIN docentes d ON d.id = m.docente_id;
