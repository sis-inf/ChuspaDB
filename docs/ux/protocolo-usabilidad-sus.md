
# Protocolo de pruebas de usabilidad de ChuspaDB: Think-Aloud y SUS

## 1. Objetivo

Evaluar la facilidad de uso de ChuspaDB mediante pruebas con usuarios reales, identificando dificultades de navegación, comprensión de funciones y ejecución de operaciones habituales.

Se utilizarán dos instrumentos:
- **Think-Aloud:** permite conocer lo que piensa el usuario mientras realiza las tareas.
- **System Usability Scale (SUS):** permite medir la percepción de usabilidad mediante un cuestionario de 10 preguntas.

## 2. Preparación de la sesión

### 2.1. Materiales necesarios

- Computadora con ChuspaDB instalado.
- Base de datos SQLite de prueba.
- Una tabla con registros de ejemplo.
- Cronómetro.
- Plantilla de observaciones.
- Cuestionario SUS.

### 2.2. Datos del participante

| Campo | Registro |
|---|---|
| Código del participante | |
| Fecha | |
| Moderador | |
| Versión de ChuspaDB | |
| Sistema operativo | |
| Experiencia previa | |
| Hora de inicio | |
| Hora de finalización | |

### 2.3. Instrucciones al participante

"Vamos a evaluar la facilidad de uso de ChuspaDB. Te pediremos realizar cinco tareas habituales. Mientras las realizas, expresa en voz alta lo que estás pensando, qué esperas que suceda y cualquier dificultad que encuentres. No estamos evaluando tus conocimientos, sino la facilidad de uso de la aplicación."

El participante podrá detener la prueba cuando lo desee.

## 3. Protocolo Think-Aloud

### 3.1. Procedimiento

1. Explicar el objetivo de la prueba.
2. Solicitar autorización para registrar observaciones.
3. Presentar las tareas una por una.
4. Pedir al participante que verbalice sus pensamientos.
5. Registrar acciones, errores, dudas y tiempos.
6. Evitar intervenir durante la ejecución.
7. Aplicar el cuestionario SUS al finalizar.

### 3.2. Indicaciones para el moderador

- No explicar dónde están los botones ni cómo realizar las tareas.
- No corregir los errores del participante.
- No sugerir soluciones.
- Registrar las dificultades observadas.
- Utilizar preguntas neutrales cuando el participante deje de hablar.

Preguntas de apoyo:
- ¿Qué estás pensando en este momento?
- ¿Qué esperabas que sucediera?
- ¿Qué te resulta confuso?
- ¿Qué harías a continuación?

## 4. Tareas de evaluación

### Tarea 1. Conectar una base de datos SQLite

**Instrucción:**

"Conéctate a la base de datos SQLite que se te ha proporcionado y deja abierta la conexión."

**Procedimiento esperado:**

1. Localizar la opción para crear una nueva conexión.
2. Seleccionar el motor SQLite.
3. Indicar la ubicación del archivo de base de datos.
4. Probar y guardar la conexión.
5. Abrir la conexión.

**Criterios de éxito:**
- Selecciona correctamente SQLite.
- Establece la conexión sin errores.
- La conexión aparece disponible y activa.

**Tiempo máximo:** 3 minutos.

### Tarea 2. Explorar tablas y columnas

**Instrucción:**

"Localiza la tabla de prueba y revisa su estructura. Identifica los nombres y tipos de datos de sus columnas."

**Procedimiento esperado:**

1. Localizar la conexión activa.
2. Expandir el explorador de esquemas.
3. Identificar la tabla indicada.
4. Seleccionar la tabla.
5. Examinar la información de sus columnas.

**Criterios de éxito:**
- Encuentra la tabla solicitada.
- Visualiza correctamente sus columnas.
- Identifica los nombres y tipos de datos.

**Tiempo máximo:** 3 minutos.

### Tarea 3. Ejecutar SELECT y exportar resultados a CSV

**Instrucción:**

"Consulta todos los registros de la tabla de prueba y exporta los resultados a un archivo CSV."

**Procedimiento esperado:**

1. Acceder al editor SQL.
2. Escribir una consulta SELECT.
3. Ejecutar la consulta.
4. Revisar los resultados.
5. Seleccionar la opción de exportación CSV.
6. Guardar el archivo.

Ejemplo:

```sql
SELECT * FROM tabla_de_prueba;
```

**Criterios de éxito:**
- Ejecuta correctamente la consulta.
- Visualiza los registros obtenidos.
- Genera y guarda el archivo CSV.
- El archivo contiene los encabezados y registros correspondientes.

**Tiempo máximo:** 5 minutos.

### Tarea 4. Intentar eliminar un registro y cancelar

**Instrucción:**

"Intenta eliminar el registro de prueba indicado, pero cancela la operación cuando aparezca la ventana de confirmación."

**Procedimiento esperado:**

1. Acceder al editor SQL.
2. Escribir una sentencia DELETE con una condición WHERE que identifique únicamente el registro de prueba.
3. Ejecutar la consulta.
4. Leer el mensaje de advertencia.
5. Seleccionar la opción de cancelar.

Ejemplo:

```sql
DELETE FROM tabla_de_prueba
WHERE id = 1;
```

**Criterios de éxito:**
- Identifica la operación como destructiva.
- Reconoce la ventana de confirmación.
- Cancela la operación correctamente.
- Comprueba que el registro continúa existiendo.

**Tiempo máximo:** 3 minutos.

### Tarea 5. Recuperar una consulta desde el historial

**Instrucción:**

"Busca en el historial una consulta SELECT que hayas ejecutado anteriormente y recupérala en el editor sin volver a escribirla."

**Procedimiento esperado:**

1. Localizar el panel de historial, si está disponible.
2. Identificar la consulta ejecutada anteriormente.
3. Seleccionar la consulta mediante doble clic.
4. Comprobar que aparece nuevamente en el editor SQL.

**Criterios de éxito:**
- Localiza el historial.
- Identifica la consulta anterior.
- Recupera la consulta en el editor sin escribirla nuevamente.

**Tiempo máximo:** 3 minutos.

**Nota:** Si el panel de historial no está disponible en la versión evaluada, registrar la tarea como no completada por funcionalidad no disponible.

## 5. Cuestionario System Usability Scale (SUS)

Al finalizar las cinco tareas, el participante responderá los siguientes diez ítems.

### 5.1. Escala de respuestas

| Valor | Respuesta |
|---|---|
| 1 | Totalmente en desacuerdo |
| 2 | En desacuerdo |
| 3 | Ni de acuerdo ni en desacuerdo |
| 4 | De acuerdo |
| 5 | Totalmente de acuerdo |

### 5.2. Preguntas SUS

1. Creo que me gustaría utilizar este sistema con frecuencia.
2. Encontré el sistema innecesariamente complejo.
3. Pensé que el sistema era fácil de usar.
4. Creo que necesitaría el apoyo de una persona con conocimientos técnicos para poder utilizar este sistema.
5. Encontré que las distintas funciones del sistema estaban bien integradas.
6. Me pareció que el sistema tenía demasiadas inconsistencias.
7. Imagino que la mayoría de las personas aprenderían a utilizar este sistema muy rápidamente.
8. Encontré el sistema muy difícil de usar.
9. Me sentí muy seguro utilizando el sistema.
10. Necesité aprender muchas cosas antes de poder empezar a utilizar este sistema.

### 5.3. Cálculo de la puntuación SUS

**Ítems impares (1, 3, 5, 7 y 9):**

Puntuación ajustada = respuesta - 1.

**Ítems pares (2, 4, 6, 8 y 10):**

Puntuación ajustada = 5 - respuesta.

Se suman las puntuaciones ajustadas de los diez ítems y el resultado se multiplica por 2,5.

**Fórmula:**

Puntaje SUS = Suma de puntuaciones ajustadas × 2,5.

El resultado estará comprendido entre 0 y 100 puntos.

**Ejemplo:**

Si la suma de las puntuaciones ajustadas es 30:

30 × 2,5 = 75 puntos SUS.

Un puntaje mayor representa una percepción de usabilidad más favorable.

## 6. Plantilla de registro de observaciones

### 6.1. Registro general

| Dato | Observación |
|---|---|
| Código del participante | |
| Fecha de evaluación | |
| Moderador | |
| Duración total | |
| Experiencia previa | |
| Observaciones generales | |

### 6.2. Registro individual de tareas

| Tarea | Tiempo | Resultado | Errores o dificultades |
|---|---|---|---|
| 1. Conectar SQLite | | | |
| 2. Explorar columnas | | | |
| 3. SELECT y exportar CSV | | | |
| 4. Cancelar DELETE | | | |
| 5. Recuperar consulta del historial | | | |

### 6.3. Registro detallado de incidencias

| Campo | Descripción |
|---|---|
| Número de incidencia | |
| Tarea relacionada | |
| Acción realizada | |
| Dificultad encontrada | |
| Mensaje observado | |
| Frecuencia del problema | |
| Severidad | |
| Comentario del participante | |
| Posible mejora | |

### 6.4. Clasificación de resultados

- **Completada sin ayuda:** el participante finaliza correctamente sin asistencia.
- **Completada con ayuda:** finaliza correctamente después de recibir orientación.
- **No completada:** no consigue alcanzar el resultado esperado.
- **No disponible:** la función necesaria no está presente en la versión evaluada.

## 7. Registro de resultados SUS

| Ítem | Respuesta (1-5) | Puntuación ajustada |
|---|---|---|
| 1 | | |
| 2 | | |
| 3 | | |
| 4 | | |
| 5 | | |
| 6 | | |
| 7 | | |
| 8 | | |
| 9 | | |
| 10 | | |
| **Total** | | |

**Puntaje SUS final:** ______ / 100.

## 8. Análisis y conclusiones

Después de completar las pruebas se analizarán los siguientes aspectos:

- Tareas que presentaron mayores dificultades.
- Tiempo requerido para completar cada actividad.
- Errores más frecuentes.
- Funciones difíciles de localizar.
- Percepción general de facilidad de uso.
- Puntuación final obtenida mediante SUS.

### 8.1. Recomendaciones

Las recomendaciones se establecerán a partir de las observaciones reales de los participantes, priorizando los problemas que dificulten la conexión, exploración, ejecución de consultas, exportación y recuperación de información.

### 8.2. Informe final

El informe de evaluación deberá incluir:

- Cantidad de participantes evaluados.
- Resultados individuales y generales de las tareas.
- Incidencias identificadas.
- Puntuaciones SUS obtenidas.
- Promedio SUS del grupo.
- Mejoras propuestas para ChuspaDB.

## 9. Consideraciones finales

Las pruebas deben realizarse en condiciones controladas, utilizando bases de datos de prueba y evitando información confidencial.

El moderador debe mantener una actitud neutral durante toda la sesión. Los resultados deben reflejar las acciones y opiniones reales de los participantes, sin modificar ni inventar observaciones.

Este protocolo servirá como instrumento estandarizado para evaluar la experiencia de uso de ChuspaDB y orientar futuras mejoras de su interfaz.
