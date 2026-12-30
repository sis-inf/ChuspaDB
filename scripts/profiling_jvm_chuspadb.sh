#!/usr/bin/env bash
#
# profiling_jvm_chuspadb.sh
# Ejecuta ChuspaDB con Java Flight Recorder (JFR) para perfilar CPU,
# asignaciones de memoria y pausas de GC. Ver --help.
#
set -euo pipefail

NOMBRE_SCRIPT="$(basename "$0")"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

JAVA_BIN="${JAVA_BIN:-java}"
OUT_DIR=""
DURACION="60s"
SETTINGS="profile"
JAR_PATH=""
NOMBRE_ARCHIVO=""

uso() {
  cat <<EOF
Uso: ${NOMBRE_SCRIPT} [opciones]

Ejecuta ChuspaDB con Java Flight Recorder (JFR) y muestra los comandos
para analizar el archivo .jfr generado.

Opciones:
  --out DIR          Directorio donde guardar el .jfr. Si se omite, se crea
                     un directorio temporal.
  --duration TIEMPO  Duración de la grabación: 30s, 5m o 1h.
                     Por defecto: 60s. También se acepta un número de segundos.
  --settings PERFIL  Configuración JFR: profile, default o ruta a un .jfc.
                     Por defecto: profile.
  --jar ARCHIVO      Jar ejecutable de ChuspaDB. Si se omite, se busca
                     target/*-shaded.jar y, si no existe, se compila con Maven.
  --name ARCHIVO     Nombre del archivo .jfr. Por defecto se usa la fecha.
  --java EJECUTABLE  Binario de Java a usar (por defecto: java o JAVA_BIN).
  -h, --help         Muestra esta ayuda.

Variables de entorno:
  JAVA_BIN           Binario de Java (equivale a --java).
  TMPDIR             Directorio base para el directorio temporal.

Ejemplos:
  ./scripts/profiling_jvm_chuspadb.sh --duration=5m --out=./perfiles
  ./scripts/profiling_jvm_chuspadb.sh --jar=target/chuspadb-0.1.0-shaded.jar

Análisis posterior:
  jfr summary ARCHIVO.jfr
  jfr print --events jdk.ExecutionSample ARCHIVO.jfr
  jfr print --events jdk.ObjectAllocationSample ARCHIVO.jfr
  jmc ARCHIVO.jfr
EOF
}

error() {
  echo "Error: $*" >&2
}

die() {
  error "$@"
  exit 1
}

requerir_valor() {
  if [[ -z "${2:-}" ]]; then
    die "La opción $1 requiere un valor."
  fi
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --out)
      requerir_valor "$1" "${2:-}"
      OUT_DIR="$2"
      shift 2
      ;;
    --out=*)
      OUT_DIR="${1#*=}"
      shift
      ;;
    --duration)
      requerir_valor "$1" "${2:-}"
      DURACION="$2"
      shift 2
      ;;
    --duration=*)
      DURACION="${1#*=}"
      shift
      ;;
    --settings)
      requerir_valor "$1" "${2:-}"
      SETTINGS="$2"
      shift 2
      ;;
    --settings=*)
      SETTINGS="${1#*=}"
      shift
      ;;
    --jar)
      requerir_valor "$1" "${2:-}"
      JAR_PATH="$2"
      shift 2
      ;;
    --jar=*)
      JAR_PATH="${1#*=}"
      shift
      ;;
    --name)
      requerir_valor "$1" "${2:-}"
      NOMBRE_ARCHIVO="$2"
      shift 2
      ;;
    --name=*)
      NOMBRE_ARCHIVO="${1#*=}"
      shift
      ;;
    --java)
      requerir_valor "$1" "${2:-}"
      JAVA_BIN="$2"
      shift 2
      ;;
    --java=*)
      JAVA_BIN="${1#*=}"
      shift
      ;;
    -h|--help)
      uso
      exit 0
      ;;
    *)
      error "Opción desconocida: $1"
      uso >&2
      exit 1
      ;;
  esac
done

# Normaliza la duración: un número sin unidad se interpreta como segundos.
if [[ "$DURACION" =~ ^[0-9]+$ ]]; then
  DURACION="${DURACION}s"
fi
if [[ ! "$DURACION" =~ ^[0-9]+[smh]$ ]]; then
  die "Duración inválida: $DURACION. Usa, por ejemplo, 30s, 5m o 1h."
fi
if (( 10#${DURACION%?} <= 0 )); then
  die "La duración debe ser mayor que cero."
fi

# Verifica que el binario de Java exista y que sea JDK 17 o superior.
command -v "$JAVA_BIN" >/dev/null 2>&1 || \
  die "No se encontró el binario de Java: $JAVA_BIN. Instala un JDK 17 o superior."

SALIDA_VERSION="$("$JAVA_BIN" -version 2>&1)"
VERSION_JAVA="${SALIDA_VERSION%%$'\n'*}"
if [[ "$VERSION_JAVA" =~ version\ \"([0-9]+)(\.([0-9]+))? ]]; then
  MAJOR="${BASH_REMATCH[1]}"
  if [[ "$MAJOR" == "1" ]]; then
    MAJOR="${BASH_REMATCH[3]}"
  fi
else
  die "No se pudo determinar la versión de Java: $VERSION_JAVA"
fi
[[ "$MAJOR" =~ ^[0-9]+$ ]] || die "Versión de Java no reconocida: $VERSION_JAVA"
if (( MAJOR < 17 )); then
  die "Se requiere JDK 17 o superior. Detectado: $VERSION_JAVA"
fi

# Localiza la herramienta jfr del mismo JDK cuando sea posible.
SALIDA_PROPIEDADES="$("$JAVA_BIN" -XshowSettings:properties -version 2>&1)"
JAVA_HOME_DETECTADO="$(printf '%s\n' "$SALIDA_PROPIEDADES" | sed -n 's/^ *java.home = //p')"
JAVA_HOME_DETECTADO="${JAVA_HOME_DETECTADO%%$'\n'*}"
JFR_BIN=""
if [[ -n "$JAVA_HOME_DETECTADO" && -x "$JAVA_HOME_DETECTADO/bin/jfr" ]]; then
  JFR_BIN="$JAVA_HOME_DETECTADO/bin/jfr"
elif command -v jfr >/dev/null 2>&1; then
  JFR_BIN="$(command -v jfr)"
else
  echo "Advertencia: no se encontró la herramienta 'jfr'. Podrás analizar el archivo con JDK Mission Control." >&2
  JFR_BIN="jfr"
fi

# Se ejecuta desde la raíz del repositorio para encontrar pom.xml y target/.
cd "$ROOT_DIR"
[[ -f pom.xml ]] || die "No se encontró pom.xml en $ROOT_DIR."

if [[ -n "$JAR_PATH" ]]; then
  [[ "$JAR_PATH" = /* ]] || JAR_PATH="$ROOT_DIR/$JAR_PATH"
else
  JAR_PATH="$(find target -maxdepth 1 -type f -name '*-shaded.jar' -print -quit 2>/dev/null || true)"
  if [[ -z "$JAR_PATH" ]]; then
    command -v mvn >/dev/null 2>&1 || \
      die "No hay target/*-shaded.jar y Maven no está instalado. Compila el proyecto o usa --jar."
    echo "==> No se encontró un jar ejecutable; compilando con Maven..."
    mvn -B -q -DskipTests package
    JAR_PATH="$(find target -maxdepth 1 -type f -name '*-shaded.jar' -print -quit 2>/dev/null || true)"
    [[ -n "$JAR_PATH" ]] || die "Maven no generó target/*-shaded.jar."
  fi
fi
[[ -f "$JAR_PATH" ]] || die "No existe el jar indicado: $JAR_PATH"

# Prepara el directorio de salida.
if [[ -z "$OUT_DIR" ]]; then
  OUT_DIR="$(mktemp -d "${TMPDIR:-/tmp}/chuspadb-jfr.XXXXXX")"
else
  mkdir -p "$OUT_DIR"
  OUT_DIR="$(cd "$OUT_DIR" && pwd)"
fi

if [[ -z "$NOMBRE_ARCHIVO" ]]; then
  NOMBRE_ARCHIVO="chuspadb-$(date +%Y%m%d-%H%M%S).jfr"
fi
[[ "$NOMBRE_ARCHIVO" == *.jfr ]] || NOMBRE_ARCHIVO="${NOMBRE_ARCHIVO}.jfr"
[[ "$NOMBRE_ARCHIVO" != */* ]] || die "El nombre no puede incluir rutas; usa --out para el directorio."

JFR_FILE="$OUT_DIR/$NOMBRE_ARCHIVO"
[[ "$JFR_FILE" != *","* ]] || die "La ruta del .jfr no puede contener comas."

if [[ "$SETTINGS" != "profile" && "$SETTINGS" != "default" ]]; then
  [[ -f "$ROOT_DIR/$SETTINGS" ]] || [[ -f "$SETTINGS" ]] || \
    die "No existe el archivo de configuración JFR: $SETTINGS"
fi

JFR_OPTION="-XX:StartFlightRecording=filename=${JFR_FILE},settings=${SETTINGS},dumponexit=true,duration=${DURACION}"

mostrar_analisis() {
  cat <<EOF

Análisis del perfil JFR:
  ${JFR_BIN} summary "${JFR_FILE}"
  ${JFR_BIN} print --events jdk.ExecutionSample --stack-depth 64 "${JFR_FILE}"
  ${JFR_BIN} print --events jdk.ObjectAllocationSample --stack-depth 64 "${JFR_FILE}"
  ${JFR_BIN} print --events jdk.GarbageCollection "${JFR_FILE}"

Para ver gráficos de CPU, asignaciones y pausas de GC, abre el archivo con
JDK Mission Control:
  jmc "${JFR_FILE}"
EOF
}

echo "==> Java: $VERSION_JAVA"
echo "==> ChuspaDB: $JAR_PATH"
echo "==> Grabación JFR: $JFR_FILE"
echo "==> Duración: $DURACION (settings=${SETTINGS})"
mostrar_analisis

set +e
"$JAVA_BIN" "$JFR_OPTION" -jar "$JAR_PATH"
ESTADO_APP=$?
set -e

if [[ -f "$JFR_FILE" ]]; then
  echo
  echo "==> Grabación JFR generada: $JFR_FILE"
  mostrar_analisis
else
  error "No se generó el archivo JFR esperado: $JFR_FILE"
  if (( ESTADO_APP == 0 )); then
    ESTADO_APP=1
  fi
fi

exit "$ESTADO_APP"
