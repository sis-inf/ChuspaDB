# Backlog de priorización y KPIs de producto

## 1. Objetivo

Definir una propuesta de funcionalidades futuras para ChuspaDB mediante las técnicas de priorización MoSCoW y RICE. Complementariamente, establecer historias de usuario con criterios de aceptación en formato BDD (Gherkin) y métricas para evaluar el desempeño técnico y la adopción del producto.

**Nota:** Las funcionalidades, puntuaciones, objetivos y umbrales de este documento son propuestas de planificación. No representan funcionalidades implementadas ni resultados medidos del sistema.

## 2. Criterios de priorización

### 2.1. Método MoSCoW

Las funcionalidades se clasifican según su importancia:

- **Must have:** indispensable para alcanzar el objetivo de la versión.
- **Should have:** importante, pero el producto puede funcionar sin ella temporalmente.
- **Could have:** conveniente, pero de menor prioridad.
- **Won't have (por ahora):** fuera del alcance de la planificación actual.

### 2.2. Método RICE

Se utiliza la siguiente fórmula:

**RICE = (Reach × Impact × Confidence) / Effort**

Donde:

- **Reach:** cantidad estimada de usuarios que podrían beneficiarse durante un periodo definido.
- **Impact:** impacto esperado en una escala de 0.25 (mínimo), 0.5 (bajo), 1 (medio), 2 (alto) y 3 (muy alto).
- **Confidence:** nivel de confianza de la estimación, expresado como porcentaje.
- **Effort:** esfuerzo estimado en persona-mes.

Para esta propuesta se utiliza un horizonte hipotético de tres meses. Los valores de alcance y esfuerzo son supuestos de planificación que deberán validarse con datos reales.

## 3. Matriz de priorización del backlog

| ID | Funcionalidad propuesta | Reach | Impact | Confidence | Effort | RICE | MoSCoW |
|---|---|---:|---:|---:|---:|---:|---|
| F01 | Mejorar la gestión y organización de conexiones guardadas | 40 | 2 | 90% | 2 | 36.00 | Must have |
| F02 | Incorporar respaldo y restauración de configuraciones | 35 | 3 | 85% | 3 | 29.75 | Must have |
| F03 | Ampliar la exportación de resultados y opciones de formato | 30 | 2 | 90% | 2 | 27.00 | Should have |
| F04 | Mejorar la búsqueda y filtrado del historial de consultas | 30 | 2 | 85% | 2 | 25.50 | Should have |
| F05 | Incorporar perfiles y preferencias de usuario | 25 | 2 | 80% | 2 | 20.00 | Should have |
| F06 | Agregar estadísticas de ejecución de consultas | 25 | 2 | 80% | 3 | 13.33 | Should have |
| F07 | Incorporar documentación contextual dentro de la aplicación | 30 | 1 | 90% | 2 | 13.50 | Could have |
| F08 | Mejorar la personalización visual de la interfaz | 20 | 1 | 90% | 2 | 9.00 | Could have |
| F09 | Incorporar un sistema de notificaciones configurables | 15 | 1 | 75% | 2 | 5.63 | Could have |
| F10 | Incorporar colaboración y compartición de consultas entre usuarios | 20 | 2 | 50% | 5 | 4.00 | Won't have (por ahora) |

### 3.1. Interpretación

Las puntuaciones RICE permiten comparar las propuestas bajo los supuestos establecidos. No constituyen mediciones reales de demanda.

Las funcionalidades F01 y F02 se consideran prioritarias por su impacto esperado en la gestión de conexiones y la protección de configuraciones. F03 y F04 buscan mejorar tareas relacionadas con resultados e historial. Las demás propuestas se plantean como mejoras complementarias o de alcance posterior.

La clasificación MoSCoW representa una decisión inicial de planificación y puede cambiar después de validar las necesidades de los usuarios y el esfuerzo técnico.

## 4. Historias de usuario y criterios BDD

Las siguientes historias describen comportamientos esperados para las funcionalidades propuestas. Se expresan mediante Dado, Cuando y Entonces.

### HU01. Organizar conexiones guardadas

**Como** usuario de ChuspaDB,
**quiero** organizar mis conexiones guardadas,
**para** identificarlas y seleccionarlas con mayor facilidad.

```gherkin
Característica: Organización de conexiones guardadas

  Escenario: Asignar un nombre descriptivo a una conexión
    Dado que el usuario tiene una conexión guardada
    Cuando modifica el nombre descriptivo de la conexión
    Entonces el sistema debe conservar el nuevo nombre

  Escenario: Consultar las conexiones organizadas
    Dado que existen varias conexiones guardadas
    Cuando el usuario abre la lista de conexiones
    Entonces el sistema debe mostrar las conexiones disponibles
```

### HU02. Respaldar y restaurar configuraciones

**Como** usuario de ChuspaDB,
**quiero** respaldar y restaurar mis configuraciones,
**para** recuperar mis preferencias y conexiones cuando sea necesario.

```gherkin
Característica: Respaldo y restauración de configuraciones

  Escenario: Generar un respaldo
    Dado que el usuario tiene configuraciones registradas
    Cuando solicita generar un respaldo
    Entonces el sistema debe generar un archivo de respaldo

  Escenario: Restaurar un respaldo válido
    Dado que el usuario dispone de un archivo de respaldo válido
    Cuando solicita restaurar las configuraciones
    Entonces el sistema debe recuperar los datos incluidos en el respaldo
```

### HU03. Exportar resultados

**Como** usuario de ChuspaDB,
**quiero** disponer de opciones de exportación de resultados,
**para** utilizar la información obtenida fuera de la aplicación.

```gherkin
Característica: Exportación de resultados

  Escenario: Exportar resultados de una consulta
    Dado que una consulta produjo resultados
    Cuando el usuario selecciona un formato de exportación disponible
    Entonces el sistema debe generar un archivo con los resultados

  Escenario: Gestionar una exportación sin resultados
    Dado que una consulta no produjo registros
    Cuando el usuario solicita exportar los resultados
    Entonces el sistema debe informar que no existen registros para exportar
```

### HU04. Buscar en el historial

**Como** usuario de ChuspaDB,
**quiero** buscar y filtrar consultas anteriores,
**para** localizar rápidamente una consulta específica.

```gherkin
Característica: Búsqueda en el historial

  Escenario: Buscar una consulta existente
    Dado que el historial contiene consultas registradas
    Cuando el usuario introduce un término de búsqueda
    Entonces el sistema debe mostrar las consultas coincidentes

  Escenario: Buscar una consulta inexistente
    Dado que el historial no contiene coincidencias
    Cuando el usuario realiza una búsqueda
    Entonces el sistema debe informar que no se encontraron resultados
```

### HU05. Consultar estadísticas de ejecución

**Como** usuario de ChuspaDB,
**quiero** consultar estadísticas de ejecución,
**para** comprender el comportamiento de las consultas realizadas.

```gherkin
Característica: Estadísticas de ejecución

  Escenario: Consultar estadísticas disponibles
    Dado que existen registros de ejecución
    Cuando el usuario abre la sección de estadísticas
    Entonces el sistema debe mostrar las métricas disponibles

  Escenario: Consultar estadísticas sin registros
    Dado que todavía no existen registros de ejecución
    Cuando el usuario abre la sección de estadísticas
    Entonces el sistema debe informar que no hay datos disponibles
```

### HU06. Configurar preferencias de usuario

**Como** usuario de ChuspaDB,
**quiero** configurar mis preferencias,
**para** adaptar la aplicación a mi forma de trabajo.

```gherkin
Característica: Preferencias de usuario

  Escenario: Guardar preferencias
    Dado que el usuario modifica sus preferencias
    Cuando confirma los cambios
    Entonces el sistema debe guardar las preferencias configuradas

  Escenario: Recuperar preferencias guardadas
    Dado que el usuario tiene preferencias previamente guardadas
    Cuando vuelve a abrir la aplicación
    Entonces el sistema debe recuperar las preferencias disponibles
```

## 5. KPIs técnicos

Los KPIs técnicos permitirán evaluar el comportamiento, la estabilidad y la calidad del sistema.

| KPI | Descripción | Método de cálculo | Unidad |
|---|---|---|---|
| Tiempo de ejecución de consultas | Tiempo empleado en ejecutar una consulta | Tiempo de finalización - tiempo de inicio | Milisegundos |
| Tasa de consultas exitosas | Proporción de consultas ejecutadas correctamente | (Consultas exitosas / Total de consultas) × 100 | Porcentaje |
| Tasa de errores | Proporción de operaciones que terminan con error | (Operaciones con error / Total de operaciones) × 100 | Porcentaje |
| Disponibilidad de conexión | Proporción de intentos de conexión exitosos | (Conexiones exitosas / Total de intentos) × 100 | Porcentaje |
| Tiempo de respuesta de interfaz | Tiempo que tarda la interfaz en responder a una acción | Tiempo de respuesta medido por operación | Milisegundos |
| Incidencias detectadas | Cantidad de defectos registrados durante un periodo | Conteo de incidencias | Número |

## 6. KPIs de adopción del producto

Estos indicadores permitirán evaluar el uso y la aceptación de ChuspaDB.

| KPI | Descripción | Método de cálculo | Unidad |
|---|---|---|---|
| Usuarios activos | Usuarios que utilizaron el sistema durante un periodo | Conteo de usuarios activos únicos | Usuarios |
| Frecuencia de uso | Cantidad de sesiones por usuario | Total de sesiones / Usuarios activos | Sesiones por usuario |
| Consultas por usuario | Promedio de consultas realizadas | Total de consultas / Usuarios activos | Consultas |
| Retención de usuarios | Usuarios que regresan después de su primera utilización | (Usuarios que regresan / Usuarios del periodo inicial) × 100 | Porcentaje |
| Uso de exportación | Proporción de usuarios que exportan resultados | (Usuarios que exportaron / Usuarios activos) × 100 | Porcentaje |
| Satisfacción del usuario | Valoración obtenida mediante encuestas | Promedio de puntuaciones recibidas | Escala definida |

## 7. Seguimiento y evaluación

Para utilizar estos indicadores se propone el siguiente procedimiento:

1. Definir el periodo de medición y los responsables de recopilar los datos.
2. Establecer una línea base mediante pruebas y observaciones del sistema.
3. Registrar las mediciones técnicas y de adopción sin recopilar información innecesaria.
4. Comparar los resultados entre periodos.
5. Identificar desviaciones y oportunidades de mejora.
6. Revisar las prioridades del backlog según los resultados obtenidos.

### 7.1. Metas iniciales propuestas

Las siguientes metas son objetivos tentativos para una futura evaluación y no resultados actuales del sistema.

| Indicador | Meta propuesta |
|---|---:|
| Tasa de consultas exitosas | ≥ 95% |
| Tasa de errores | ≤ 5% |
| Disponibilidad de conexión en pruebas | ≥ 95% |
| Satisfacción del usuario | ≥ 4/5 |
| Retención de usuarios | ≥ 60% |

Las metas deberán revisarse después de obtener una línea base y realizar pruebas con usuarios.

## 8. Consideraciones finales

La matriz MoSCoW y el método RICE proporcionan una base para ordenar las funcionalidades futuras de ChuspaDB. Las historias BDD permiten expresar los comportamientos esperados mediante criterios verificables, mientras que los KPIs técnicos y de adopción facilitan evaluar los resultados de futuras mejoras.

La priorización definitiva deberá validarse con el equipo del proyecto, considerando las necesidades de los usuarios, la viabilidad técnica y los recursos disponibles.