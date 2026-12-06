#!/usr/bin/env bash
#
# respaldo-config-chuspadb.sh
# Respaldo y restauración del perfil local de ChuspaDB (~/.ChuspaDB):
# conexiones, historial y favoritos.
#
set -euo pipefail
umask 077

NOMBRE_SCRIPT="$(basename "$0")"
DIR_CONFIG_DEFECTO="${HOME}/.ChuspaDB"
DIR_RESPALDOS_DEFECTO="${HOME}/respaldos-chuspadb"
TMP_RESTAURACION=""

uso() {
  cat <<EOF
Uso: ${NOMBRE_SCRIPT} <subcomando> [opciones]

Subcomandos:
  backup [--dir DIR] [--dest DIR]
      Empaqueta el directorio de configuración en un .tar.gz con fecha.
      --dir   Directorio a respaldar (por defecto: ${DIR_CONFIG_DEFECTO})
      --dest  Directorio de destino   (por defecto: ${DIR_RESPALDOS_DEFECTO})

  restore ARCHIVO.tar.gz [--dir DIR]
      Restaura un respaldo. Valida el archivo y conexiones.json antes de tocar nada.
      Si ya existe una configuración, se conserva como DIR.pre-restore-FECHA.
      --dir   Directorio de destino (por defecto: ${DIR_CONFIG_DEFECTO})

  --help, -h
      Muestra esta ayuda.

Permisos: el respaldo queda con modo 600; lo restaurado con 700 (directorios) y 600 (archivos).
Requiere: tar y (jq o python3) para validar JSON.

Ejemplos:
  ${NOMBRE_SCRIPT} backup
  ${NOMBRE_SCRIPT} restore ~/respaldos-chuspadb/chuspadb-config-20261206-101500.tar.gz
EOF
}

error() { echo "Error: $*" >&2; }
die() { error "$@"; exit 1; }

limpiar() {
  if [[ -n "$TMP_RESTAURACION" ]]; then
    rm -rf "$TMP_RESTAURACION"
  fi
}
trap limpiar EXIT

requerir_valor() {
  if [[ -z "${2:-}" ]]; then
    die "La opción $1 requiere un valor."
  fi
}

validar_json() {
  local archivo="$1"
  if command -v jq >/dev/null 2>&1; then
    jq empty "$archivo" >/dev/null 2>&1
  elif command -v python3 >/dev/null 2>&1; then
    python3 -c 'import json, sys; json.load(open(sys.argv[1], encoding="utf-8"))' "$archivo" >/dev/null 2>&1
  else
    die "Se requiere jq o python3 para validar JSON."
  fi
}

cmd_backup() {
  local dir="$DIR_CONFIG_DEFECTO"
  local destino="$DIR_RESPALDOS_DEFECTO"

  while [[ $# -gt 0 ]]; do
    case "$1" in
      --dir)  requerir_valor "$1" "${2:-}"; dir="$2"; shift 2 ;;
      --dest) requerir_valor "$1" "${2:-}"; destino="$2"; shift 2 ;;
      -h|--help) uso; exit 0 ;;
      *) die "Opción desconocida para backup: $1" ;;
    esac
  done

  [[ -d "$dir" ]] || die "El directorio de configuración no existe: $dir"
  [[ -f "$dir/conexiones.json" ]] || die "No se encontró $dir/conexiones.json"
  validar_json "$dir/conexiones.json" || die "conexiones.json no es un JSON válido."

  mkdir -p "$destino"
  chmod 700 "$destino"

  local archivo
  archivo="${destino}/chuspadb-config-$(date +%Y%m%d-%H%M%S).tar.gz"
  tar -czf "$archivo" -C "$dir" .
  chmod 600 "$archivo"

  echo "Respaldo creado: $archivo"
}

cmd_restore() {
  local archivo=""
  local dir="$DIR_CONFIG_DEFECTO"

  while [[ $# -gt 0 ]]; do
    case "$1" in
      --dir) requerir_valor "$1" "${2:-}"; dir="$2"; shift 2 ;;
      -h|--help) uso; exit 0 ;;
      -*) die "Opción desconocida para restore: $1" ;;
      *)
        if [[ -n "$archivo" ]]; then
          die "Solo se admite un archivo de respaldo."
        fi
        archivo="$1"
        shift
        ;;
    esac
  done

  [[ -n "$archivo" ]] || die "Indica el archivo .tar.gz a restaurar."
  [[ -f "$archivo" ]] || die "El archivo de respaldo no existe: $archivo"
  tar -tzf "$archivo" >/dev/null 2>&1 || die "El archivo no es un .tar.gz válido."

  local lista detalle
  lista="$(tar -tzf "$archivo")"
  if grep -Eq '(^/|(^|/)\.\.(/|$))' <<<"$lista"; then
    die "El respaldo contiene rutas inseguras (absolutas o con '..')."
  fi
  detalle="$(tar -tvzf "$archivo")"
  if grep -Eq '^[lh]' <<<"$detalle"; then
    die "El respaldo contiene enlaces, no permitidos por seguridad."
  fi

  TMP_RESTAURACION="$(mktemp -d)"
  tar -xzf "$archivo" -C "$TMP_RESTAURACION"

  [[ -f "$TMP_RESTAURACION/conexiones.json" ]] || die "El respaldo no contiene conexiones.json."
  validar_json "$TMP_RESTAURACION/conexiones.json" || die "conexiones.json del respaldo no es un JSON válido."

  local padre
  padre="$(dirname "$dir")"
  [[ -d "$padre" ]] || die "El directorio padre del destino no existe: $padre"

  if [[ -e "$dir" ]]; then
    local previo
    previo="${dir}.pre-restore-$(date +%Y%m%d-%H%M%S)"
    mv "$dir" "$previo"
    echo "Configuración existente conservada en: $previo"
  fi

  mkdir -p "$dir"
  cp -a "$TMP_RESTAURACION"/. "$dir"/
  chmod 700 "$dir"
  find "$dir" -type d -exec chmod 700 {} +
  find "$dir" -type f -exec chmod 600 {} +

  echo "Restauración completada en: $dir"
}

main() {
  if [[ $# -lt 1 ]]; then
    uso >&2
    exit 1
  fi

  local subcomando="$1"
  shift

  case "$subcomando" in
    backup)  cmd_backup "$@" ;;
    restore) cmd_restore "$@" ;;
    -h|--help|help) uso ;;
    *)
      error "Subcomando desconocido: $subcomando"
      uso >&2
      exit 1
      ;;
  esac
}

main "$@"
