# Protocolo de Benchmarks para Exportadores Masivos (CSV, JSON y Excel)

## 1. Objetivo

Establecer una metodología reproducible para medir y comparar el rendimiento y consumo de memoria de los exportadores masivos de **ChuspaDB** (`CSV`, `JSON` y `Excel .xlsx` con Apache POI) sobre volúmenes crecientes de datos, y definir el criterio técnico para evaluar la adopción de `SXSSFWorkbook`.

---

## 2. Entorno y Dataset de Prueba

1. **Configuración de la JVM:**
   * Fijar los límites de memoria *heap* antes de ejecutar las pruebas para garantizar mediciones comparables entre versiones:
     ```bash
     -Xms512m -Xmx2048m
     ```
   * Registrar el entorno de ejecución (versión de Java, sistema operativo, CPU, RAM disponible y tipo de almacenamiento).
2. **Dataset (`carga_masiva_stress.sql`):**
   * Cargar los datos de prueba utilizando el script `carga_masiva_stress.sql`.
   * Preparar tres conjuntos de consulta con exactamente **`10 000`**, **`50 000`** y **`100 000`** filas.

---

## 3. Escenarios y Metodología Reproducible

1. **Escenarios de carga:**
   * **10 000 filas:** Línea base de latencia y sobrecarga inicial.
   * **50 000 filas:** Evaluación de escalabilidad intermedia de memoria *heap* y tiempo de serialización.
   * **100 000 filas:** Prueba de estrés para identificar cuellos de botella y consumo elevado de RAM en Apache POI.
2. **Protocolo de ejecución:**
   * Ejecutar **2 corridas de calentamiento (*warm-up*)** previas por formato sobre `10 000` filas para estabilizar la compilación JIT de la JVM (descartar estas mediciones).
   * Ejecutar **5 corridas medidas** por cada combinación de `(Escenario × Formato)`, eliminando el archivo de salida generado entre corridas.
   * Reportar la **mediana** de las 5 corridas para cada métrica.

---

## 4. Métricas Objetivo

| Métrica | Unidad | Descripción y captura |
| :--- | :---: | :--- |
| **Tiempo total** | `ms` | Tiempo transcurrido (`System.nanoTime()`) desde el inicio de la exportación hasta el cierre del archivo en disco. |
| **Pico de memoria Heap** | `MB` | Memoria máxima utilizada en el *heap* de la JVM durante la exportación (`MemoryPoolMXBean` o `Runtime.totalMemory() - Runtime.freeMemory()`). |
| **Tamaño de archivo en disco** | `MB` | Tamaño final del archivo exportado (`Files.size(path)`) una vez cerrado el flujo de escritura. |

---

## 5. Criterio para Evaluar `SXSSFWorkbook` en Apache POI

Dado que `XSSFWorkbook` mantiene en memoria toda la estructura XML de celdas antes de escribir el archivo `.xlsx`, se debe evaluar la migración a **`SXSSFWorkbook`** (escritura por flujo con ventana deslizante en memoria) cuando en las pruebas de **`50 000`** o **`100 000`** filas se presente alguna de las siguientes condiciones:

1. **Agotamiento de memoria:** Ocurre `OutOfMemoryError` o pausas prolongadas de recolección de basura (*GC*) bajo `-Xmx2048m`.
2. **Consumo desproporcionado de Heap:** El pico de memoria *heap* de `XSSFWorkbook` crece de forma no lineal respecto a `10 000` filas o supera ampliamente el consumo observado en los exportadores `CSV` y `JSON`.
3. **Degradación de tiempo total:** La serialización en memoria penaliza significativamente el tiempo total de exportación frente a la línea base.

*(Nota: Al implementar `SXSSFWorkbook`, debe invocarse `dispose()` tras finalizar la escritura para eliminar los archivos temporales generados en disco).*

---

## 6. Plantilla de Registro de Mediciones por Versión

* **Versión / Commit:** `vX.Y.Z` (`<hash-commit>`)
* **Fecha:** `YYYY-MM-DD`
* **Entorno (SO / CPU / RAM / JVM):** `<especificaciones>`
* **Dataset:** `carga_masiva_stress.sql`

| Filas | Formato | Implementación | Tiempo Total (ms) | Pico Heap (MB) | Tamaño en Disco (MB) | Observaciones |
| :---: | :--- | :--- | :---: | :---: | :---: | :--- |
| `10 000` | CSV | Exportador CSV | — | — | — | |
| `10 000` | JSON | Exportador JSON | — | — | — | |
| `10 000` | Excel (`.xlsx`) | `XSSFWorkbook` | — | — | — | |
| `50 000` | CSV | Exportador CSV | — | — | — | |
| `50 000` | JSON | Exportador JSON | — | — | — | |
| `50 000` | Excel (`.xlsx`) | `XSSFWorkbook` | — | — | — | |
| `100 000` | CSV | Exportador CSV | — | — | — | |
| `100 000` | JSON | Exportador JSON | — | — | — | |
| `100 000` | Excel (`.xlsx`) | `XSSFWorkbook` | — | — | — | |
