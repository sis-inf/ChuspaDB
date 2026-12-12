# Informe de pruebas manuales — visor de resultados y estadísticas

- **Fecha:** 2026-12-11
- **Issue:** [#1736](https://github.com/sis-inf/ChuspaDB/issues/1736)
- **Rama de trabajo:** `test/ejecucion-visor-resultados-y-estadisticas`
- **Revisión de `dev` examinada:** `3ebcf8a46940c8ce2f2d1deec6eea9671f228a3f`
- **Sistema operativo:** Windows 11 Pro de 64 bits, compilación 26300
- **Herramientas verificadas:** Temurin OpenJDK 25.0.5.1+2 (`java -version`) y Apache Maven 3.9.12 (`mvn -version`). JavaFX 27.0.1 declarado en el `pom.xml` de la revisión.

## Resumen ejecutivo

La regla de independencia del issue exige que `tests/casos/funcionales/visor-resultados-y-estadisticas.md` esté integrado en `dev` antes de comenzar. El árbol completo de la revisión examinada devolvió cero coincidencias para esa ruta. El [PR #1711 de planificación](https://github.com/sis-inf/ChuspaDB/pull/1711) apunta a `dev` y seguía abierto, con `merged = false`. La [salida de GitHub](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) documenta esa comprobación.

La precondición bloqueó toda la suite. Los pasos de la aplicación, los resultados esperados por caso y las capturas de ejecución quedan pendientes del plan integrado.

## Métricas

| Casos previstos | Ejecutados | Pasa | Falla | Bloqueado |
| ---: | ---: | ---: | ---: | ---: |
| 13 | 0 | 0 | 0 | 13 |

## Resultados por caso

La referencia de cada fila documenta la misma precondición, común a toda la suite.

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| --- | --- | --- | --- | --- |
| DB-RES-01 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-02 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-03 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-04 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-05 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-06 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-07 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-08 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-09 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-10 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-11 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-12 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |
| DB-RES-13 | Pendiente de que el plan esté disponible en `dev`. | Bloqueado | [Verificación de la precondición](../manuales/evidencias/visor-resultados-y-estadisticas/precondicion-dev.txt) | — |

## Reproducción

Comprueba el estado de la dependencia desde un clon con el remoto `upstream` configurado.

```powershell
git fetch upstream dev
git rev-parse upstream/dev
git ls-tree -r --name-only upstream/dev -- tests/casos/funcionales/visor-resultados-y-estadisticas.md
```

Cuando aparezca el plan en `dev`, parte de esa revisión actualizada y registra su SHA. Compila con `mvn clean compile`, inicia con `mvn javafx:run` y sigue los insumos y pasos del plan para DB-RES-01 a DB-RES-13. Usa un perfil y una base SQLite de prueba. Sustituye cada estado bloqueado por el resultado observado y guarda la evidencia en `tests/manuales/evidencias/visor-resultados-y-estadisticas/`. Si se confirma un fallo, enlaza el bug correspondiente en su fila.
