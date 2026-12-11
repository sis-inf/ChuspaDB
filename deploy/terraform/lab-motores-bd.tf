# Laboratorio de motores de base de datos para probar ChuspaDB (IaC).
#
# Equivale a docker-compose.yml, pero con una plantilla declarativa de
# Terraform/OpenTofu y el proveedor kreuzwerker/docker. Crea:
#   - una red privada (bridge) para los dos motores
#   - un contenedor MySQL 8.0 y otro PostgreSQL 16, cada uno con su volumen
#   - outputs con host, puertos y cadenas JDBC listas para ChuspaDB
#
# Requisitos: Docker en ejecución y Terraform >= 1.5 u OpenTofu >= 1.6.
#
# La contraseña NO tiene valor por defecto ni se guarda en este archivo.
# Se entrega al ejecutar, por ejemplo:
#   Linux/macOS:  export TF_VAR_db_password='una-clave-de-laboratorio'
#   PowerShell:   $env:TF_VAR_db_password = 'una-clave-de-laboratorio'
# o con un archivo local terraform.tfvars (no versionar ese archivo).
#
# Uso (desde deploy/terraform):
#   terraform init
#   terraform plan
#   terraform apply
#   terraform output                      # muestra host, puertos y URLs JDBC
#   terraform destroy                     # elimina contenedores, red y volúmenes
#
# Solo para laboratorio: no usar en entornos reales.

terraform {
  required_version = ">= 1.5.0"

  required_providers {
    docker = {
      source  = "kreuzwerker/docker"
      version = "~> 3.0"
    }
  }
}

provider "docker" {}

# ---------------------------------------------------------------------------
# Variables
# ---------------------------------------------------------------------------

variable "mysql_port" {
  description = "Puerto del anfitrión que se publica para MySQL (el contenedor usa 3306)."
  type        = number
  default     = 3307

  validation {
    condition     = var.mysql_port >= 1024 && var.mysql_port <= 65535
    error_message = "mysql_port debe estar entre 1024 y 65535."
  }
}

variable "pg_port" {
  description = "Puerto del anfitrión que se publica para PostgreSQL (el contenedor usa 5432)."
  type        = number
  default     = 5433

  validation {
    condition     = var.pg_port >= 1024 && var.pg_port <= 65535
    error_message = "pg_port debe estar entre 1024 y 65535."
  }
}

variable "db_password" {
  description = "Contraseña del usuario de laboratorio y del administrador de ambos motores. Sin valor por defecto."
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.db_password) >= 8
    error_message = "db_password debe tener al menos 8 caracteres."
  }
}

variable "db_name" {
  description = "Nombre de la base de datos que se crea en cada motor."
  type        = string
  default     = "chuspadb_test"
}

variable "db_user" {
  description = "Usuario de laboratorio que se crea en cada motor."
  type        = string
  default     = "chuspa"
}

variable "host_address" {
  description = "Dirección del anfitrión donde se publican los puertos y que se usa en las URLs JDBC."
  type        = string
  default     = "127.0.0.1"
}

# ---------------------------------------------------------------------------
# Red privada
# ---------------------------------------------------------------------------

resource "docker_network" "lab" {
  name   = "chuspadb-lab-net"
  driver = "bridge"
}

# ---------------------------------------------------------------------------
# Volúmenes (los datos sobreviven a un reinicio del contenedor)
# ---------------------------------------------------------------------------

resource "docker_volume" "mysql_data" {
  name = "chuspadb-lab-mysql-data"
}

resource "docker_volume" "postgres_data" {
  name = "chuspadb-lab-postgres-data"
}

# ---------------------------------------------------------------------------
# Imágenes
# ---------------------------------------------------------------------------

resource "docker_image" "mysql" {
  name         = "mysql:8.0"
  keep_locally = true
}

resource "docker_image" "postgres" {
  name         = "postgres:16-alpine"
  keep_locally = true
}

# ---------------------------------------------------------------------------
# MySQL 8
# ---------------------------------------------------------------------------

resource "docker_container" "mysql" {
  name    = "chuspadb-lab-mysql"
  image   = docker_image.mysql.image_id
  restart = "unless-stopped"

  env = [
    "MYSQL_ROOT_PASSWORD=${var.db_password}",
    "MYSQL_DATABASE=${var.db_name}",
    "MYSQL_USER=${var.db_user}",
    "MYSQL_PASSWORD=${var.db_password}",
  ]

  ports {
    internal = 3306
    external = var.mysql_port
    ip       = var.host_address
  }

  volumes {
    volume_name    = docker_volume.mysql_data.name
    container_path = "/var/lib/mysql"
  }

  networks_advanced {
    name    = docker_network.lab.name
    aliases = ["mysql"]
  }

  healthcheck {
    test         = ["CMD-SHELL", "mysqladmin ping -h 127.0.0.1 -uroot -p\"$MYSQL_ROOT_PASSWORD\" --silent"]
    interval     = "10s"
    timeout      = "5s"
    retries      = 10
    start_period = "30s"
  }
}

# ---------------------------------------------------------------------------
# PostgreSQL 16
# ---------------------------------------------------------------------------

resource "docker_container" "postgres" {
  name    = "chuspadb-lab-postgres"
  image   = docker_image.postgres.image_id
  restart = "unless-stopped"

  env = [
    "POSTGRES_DB=${var.db_name}",
    "POSTGRES_USER=${var.db_user}",
    "POSTGRES_PASSWORD=${var.db_password}",
  ]

  ports {
    internal = 5432
    external = var.pg_port
    ip       = var.host_address
  }

  volumes {
    volume_name    = docker_volume.postgres_data.name
    container_path = "/var/lib/postgresql/data"
  }

  networks_advanced {
    name    = docker_network.lab.name
    aliases = ["postgres"]
  }

  healthcheck {
    test         = ["CMD-SHELL", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]
    interval     = "10s"
    timeout      = "5s"
    retries      = 10
    start_period = "10s"
  }
}

# ---------------------------------------------------------------------------
# Outputs (no incluyen la contraseña; se escribe aparte en ChuspaDB)
# ---------------------------------------------------------------------------

output "host" {
  description = "Host donde se publican ambos motores."
  value       = var.host_address
}

output "mysql_port" {
  description = "Puerto publicado de MySQL."
  value       = var.mysql_port
}

output "pg_port" {
  description = "Puerto publicado de PostgreSQL."
  value       = var.pg_port
}

output "db_user" {
  description = "Usuario de laboratorio de ambos motores."
  value       = var.db_user
}

output "mysql_jdbc_url" {
  description = "Cadena JDBC de MySQL para ChuspaDB."
  value       = "jdbc:mysql://${var.host_address}:${var.mysql_port}/${var.db_name}"
}

output "postgres_jdbc_url" {
  description = "Cadena JDBC de PostgreSQL para ChuspaDB."
  value       = "jdbc:postgresql://${var.host_address}:${var.pg_port}/${var.db_name}"
}
