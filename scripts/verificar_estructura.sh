#!/bin/bash

echo "Iniciando verificación de conformidad con estructura Maven..."
ERROR=0

# Los tests E2E se guardan como artefactos y no se compilan desde esta ruta.
ARCHIVOS_JAVA=$(find . -type f -name "*.java" \
    ! -path "./src/main/java/*" \
    ! -path "./src/test/java/*" \
    ! -path "./tests/automatizados/*" \
    ! -path "./scripts/*" \
    ! -path "./target/*")

if [ ! -z "$ARCHIVOS_JAVA" ]; then
    echo "[ERROR] Archivos .java detectados en rutas no permitidas:"
    echo "$ARCHIVOS_JAVA"
    ERROR=1
fi

ARCHIVOS_FXML=$(find . -type f -name "*.fxml" ! -path "./src/main/resources/*" ! -path "./target/*")

if [ ! -z "$ARCHIVOS_FXML" ]; then
    echo "[ERROR] Archivos .fxml detectados en rutas no permitidas:"
    echo "$ARCHIVOS_FXML"
    ERROR=1
fi

# Los paquetes de prueba pueden ser de integración o E2E y no requieren
# un paquete con el mismo nombre bajo src/main/java.
if [ $ERROR -eq 1 ]; then
    echo "[FALLO] La estructura del proyecto no cumple con el estándar requerido."
    exit 1
else
    echo "✅ Validación de estructura Maven exitosa."
    exit 0
fi
