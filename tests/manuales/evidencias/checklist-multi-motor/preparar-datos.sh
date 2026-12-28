#!/usr/bin/env bash
# Crea o restaura los datos del checklist DB-CHK-MOT en los tres motores
set -e

SEMILLA="INSERT INTO chk_clientes (id,nombre,email,saldo) VALUES
(1,'Ana Rojas','ana@chk.test',150.50),(2,'Luis Pérez',NULL,0.00),(3,'María Ñandú','maria@chk.test',999.99);
INSERT INTO chk_sin_pk (dato) VALUES ('x');"
BORRAR="DROP TABLE IF EXISTS chk_clientes_gen, chk_clientes, chk_sin_pk;"
TABLAS="CREATE TABLE chk_clientes (id INT PRIMARY KEY, nombre VARCHAR(100) NOT NULL, email VARCHAR(150), saldo DECIMAL(10,2) DEFAULT 0.00); CREATE TABLE chk_sin_pk (dato VARCHAR(50));"

# SQLite
rm -f /tmp/chk-multimotor.db /tmp/chk-vacia.db
sqlite3 /tmp/chk-multimotor.db "CREATE TABLE chk_clientes (id INTEGER PRIMARY KEY, nombre TEXT NOT NULL, email TEXT, saldo REAL DEFAULT 0); CREATE TABLE chk_sin_pk (dato TEXT); $SEMILLA"
sqlite3 /tmp/chk-vacia.db "VACUUM;"

# MySQL
MY="docker exec -i chuspadb-mysql mysql --default-character-set=utf8mb4"
$MY -uroot -proot_lab -e "CREATE DATABASE IF NOT EXISTS chuspa_chk; CREATE DATABASE IF NOT EXISTS chuspa_vacia;
CREATE USER IF NOT EXISTS 'chk_user'@'%' IDENTIFIED BY 'chk_pass_123';
GRANT ALL ON chuspa_chk.* TO 'chk_user'@'%'; GRANT ALL ON chuspa_vacia.* TO 'chk_user'@'%';"
$MY -uchk_user -pchk_pass_123 chuspa_chk -e "$BORRAR $TABLAS $SEMILLA"

# PostgreSQL
PG="docker exec -i chuspadb-postgres psql -v ON_ERROR_STOP=1"
$PG -U chuspa -d chuspadb_test -c "CREATE USER chk_user PASSWORD 'chk_pass_123';" || true
$PG -U chuspa -d chuspadb_test -c "CREATE DATABASE chuspa_chk OWNER chk_user;" || true
$PG -U chuspa -d chuspadb_test -c "CREATE DATABASE chuspa_vacia OWNER chk_user;" || true
$PG -U chk_user -d chuspa_chk -c "$BORRAR $TABLAS $SEMILLA"

echo "Datos listos"
