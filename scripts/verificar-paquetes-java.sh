#!/usr/bin/env bash
set -euo pipefail

RAICES=("src/main/java" "src/test/java")
errores=0
archivos_analizados=0

for raiz in "${RAICES[@]}"; do
  if [[ ! -d "$raiz" ]]; then
    continue
  fi

  while IFS= read -r -d '' archivo; do
    archivos_analizados=$((archivos_analizados + 1))

    # Ruta relativa dentro de src/main/java o src/test/java
    ruta_relativa="${archivo#"$raiz"/}"
    dir_relativo="$(dirname "$ruta_relativa")"

    if [[ "$dir_relativo" == "." ]]; then
      paquete_esperado=""
    else
      paquete_esperado="${dir_relativo//\//.}"
    fi

    linea_paquete=""
    num_linea_paquete=0
    num_linea=0

    while IFS= read -r linea || [[ -n "$linea" ]]; do
      num_linea=$((num_linea + 1))
      linea_limpia="${linea//$'\r'/}"

      # 1. Detectar la primera declaración package ...;
      if [[ -z "$linea_paquete" && "$linea_limpia" =~ ^[[:space:]]*package[[:space:]]+([a-zA-Z0-9_.]+)[[:space:]]*\; ]]; then
        paquete_declarado="${BASH_REMATCH[1]}"
        linea_paquete="$linea_limpia"
        num_linea_paquete=$num_linea

        if [[ "$paquete_declarado" != "$paquete_esperado" ]]; then
          echo "[ERROR] Paquete inconsistente en ${archivo}:${num_linea_paquete}"
          echo "        Declarado : ${linea_paquete}"
          echo "        Esperado  : package ${paquete_esperado};"
          errores=$((errores + 1))
        fi
      fi

      # 2. Detectar imports residuales de edu.sisinf.estante
      if [[ "$linea_limpia" =~ ^[[:space:]]*import[[:space:]]+(static[[:space:]]+)?edu\.sisinf\.estante(\.[a-zA-Z0-9_.*]+)?[[:space:]]*\; ]]; then
        echo "[ERROR] Import residual de edu.sisinf.estante en ${archivo}:${num_linea}"
        echo "        Declaración: ${linea_limpia}"
        errores=$((errores + 1))
      fi
    done < "$archivo"

    # 3. Verificar archivos dentro de un subdirectorio que omiten declaración package
    if [[ -n "$paquete_esperado" && -z "$linea_paquete" ]]; then
      echo "[ERROR] Declaración package faltante en ${archivo}:1"
      echo "        Esperado  : package ${paquete_esperado};"
      errores=$((errores + 1))
    fi
  done < <(find "$raiz" -type f -name "*.java" -print0 | sort -z)
done

if [[ "$errores" -gt 0 ]]; then
  echo ""
  echo "Verificación fallida: se encontraron ${errores} discrepancia(s) en ${archivos_analizados} archivo(s) .java."
  exit 1
fi

echo "Verificación exitosa: ${archivos_analizados} archivo(s) .java consistentes (0 discrepancias)."
exit 0
