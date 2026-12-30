#!/usr/bin/env bash
#
# empaquetar-instalador.sh
# Empaquetado reproducible de ChuspaDB con jpackage (JDK 17+) y Maven.
# La salida queda en dist/. Ver --help.

set -euo pipefail

APP_NAME="${APP_NAME:-ChuspaDB}"
APP_VERSION="${APP_VERSION:-1.0.0}"
MAIN_CLASS="${MAIN_CLASS:-}"
PORTABLE=false

uso() {
  cat <<'EOF'
Uso: empaquetar-instalador.sh [opciones]
Opciones:
  --portable   Genera una imagen portable (app-image) y crea portable.flag
               junto al ejecutable. Sin esta opción genera el instalador
               nativo de la plataforma.
  --help, -h   Muestra esta ayuda.
Variables opcionales:
  APP_NAME     Nombre de la aplicación (por defecto: ChuspaDB)
  APP_VERSION  Versión numérica (por defecto: 1.0.0)
  MAIN_CLASS   Clase principal (por defecto: se lee del .jar)
Requiere: JDK 17+ (jpackage) y Maven (mvn). La salida queda en dist/.
Ejemplos:
  ./scripts/empaquetar-instalador.sh --portable
  APP_VERSION=1.2.0 ./scripts/empaquetar-instalador.sh
EOF
}

error() { echo "Error: $*" >&2; exit 1; }

while [ $# -gt 0 ]; do
  case "$1" in
    --help|-h) uso; exit 0 ;;
    --portable) PORTABLE=true ;;
    *) echo "Error: opción desconocida: $1" >&2; uso >&2; exit 1 ;;
  esac
  shift
done

# --- Validación de herramientas ---
command -v mvn >/dev/null 2>&1 || error "Maven (mvn) no está instalado o no está en el PATH."
command -v jpackage >/dev/null 2>&1 || error "jpackage no está disponible. Instala un JDK 17 o superior (no solo un JRE) y revisa el PATH."
JP_MAJOR="$(jpackage --version | cut -d. -f1)"
case "$JP_MAJOR" in
  ''|*[!0-9]*) error "No se pudo determinar la versión de jpackage." ;;
esac
[ "$JP_MAJOR" -ge 17 ] || error "Se requiere JDK 17 o superior (jpackage detectado: $(jpackage --version))."

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIST_DIR="$ROOT_DIR/dist"
cd "$ROOT_DIR"
[ -f pom.xml ] || error "No se encontró pom.xml en $ROOT_DIR."

# --- Compilación ---
echo "==> Compilando con Maven..."
mvn -B -q clean package -DskipTests

# El jar ejecutable es el generado por maven-shade-plugin (*-shaded.jar):
# el jar sin sufijo no trae las dependencias ni Main-Class.
MAIN_JAR_PATH="$(find target -maxdepth 1 -type f -name '*-shaded.jar' | sort | head -n 1)"
[ -n "$MAIN_JAR_PATH" ] || error "No se encontró target/*-shaded.jar. Revisa que maven-shade-plugin se ejecute en 'mvn package'."
MAIN_JAR="$(basename "$MAIN_JAR_PATH")"
echo "==> Jar a empaquetar: $MAIN_JAR"

if [ -z "$MAIN_CLASS" ]; then
  MAIN_CLASS="$(unzip -p "$MAIN_JAR_PATH" META-INF/MANIFEST.MF 2>/dev/null | tr -d '\r' | sed -n 's/^Main-Class: *//p' | head -n 1 || true)"
fi
[ -n "$MAIN_CLASS" ] || error "No se encontró Main-Class en $MAIN_JAR. Defínela: MAIN_CLASS=paquete.Clase $0"

# --- Empaquetado ---
INPUT_DIR="$(mktemp -d)"
trap 'rm -rf "$INPUT_DIR"' EXIT
cp "$MAIN_JAR_PATH" "$INPUT_DIR/"

mkdir -p "$DIST_DIR"
ARGS=(--name "$APP_NAME" --app-version "$APP_VERSION" --input "$INPUT_DIR"
      --main-jar "$MAIN_JAR" --main-class "$MAIN_CLASS" --dest "$DIST_DIR")
if [ "$PORTABLE" = true ]; then
  rm -rf "${DIST_DIR:?}/$APP_NAME"
  ARGS+=(--type app-image)
fi

echo "==> Ejecutando jpackage..."
jpackage "${ARGS[@]}"

# --- Verificación y portable.flag ---
if [ "$PORTABLE" = true ]; then
  APP_DIR="$DIST_DIR/$APP_NAME"
  [ -d "$APP_DIR" ] || error "No se encontró la imagen generada en $APP_DIR."

  EXE=""
  if [ -f "$APP_DIR/bin/$APP_NAME" ]; then
    EXE="$APP_DIR/bin/$APP_NAME"
  elif [ -f "$APP_DIR/$APP_NAME.exe" ]; then
    EXE="$APP_DIR/$APP_NAME.exe"
  fi
  [ -n "$EXE" ] || error "La imagen no contiene el ejecutable de $APP_NAME en $APP_DIR."
  if [ "${EXE##*.}" != "exe" ] && [ ! -x "$EXE" ]; then
    error "El ejecutable $EXE no tiene permiso de ejecución."
  fi
  [ -n "$(find "$APP_DIR" -name "$MAIN_JAR" -print -quit)" ] \
    || error "La imagen no incluye $MAIN_JAR."

  FLAG_DIR="$(dirname "$EXE")"
  : > "$FLAG_DIR/portable.flag"
  echo "==> portable.flag creado en: $FLAG_DIR"
fi

echo
echo "Listo. Contenido de dist/:"
ls -1 "$DIST_DIR"
echo
echo "Verificación:"
if [ "$PORTABLE" = true ]; then
  echo "  1. ls -l \"$FLAG_DIR\"   (debe incluir portable.flag)"
  echo "  2. Ejecuta el binario de esa carpeta y confirma que la app abre."
else
  echo "  1. Instala el paquete de dist/ y confirma que la app abre."
fi
