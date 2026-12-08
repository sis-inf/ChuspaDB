\# User Personas y User Journeys de ChuspaDB



\## 1. Objetivo



Este documento define los principales perfiles de usuario de ChuspaDB y describe sus recorridos al utilizar las funcionalidades principales de la aplicación.



Su propósito es identificar necesidades, objetivos, frustraciones y oportunidades de mejora que permitan orientar las decisiones de producto y experiencia de usuario (UX).



Las personas descritas son arquetipos funcionales construidos a partir del público objetivo, las funcionalidades y las limitaciones documentadas del proyecto. No representan resultados de entrevistas o investigaciones cuantitativas con usuarios reales.



\## 2. Contexto del producto



ChuspaDB es un gestor de bases de datos de escritorio desarrollado en Java y JavaFX. Permite conectarse, explorar y administrar bases de datos mediante una interfaz gráfica.



\### 2.1. Motores soportados



\- SQLite: trabaja con un archivo local y no necesita un servidor.

\- MySQL: requiere un servidor en ejecución.

\- PostgreSQL: requiere un servidor en ejecución.



\### 2.2. Funcionalidades relevantes



\- Configuración y almacenamiento de conexiones.

\- Exploración de esquemas y tablas.

\- Editor SQL con resaltado de sintaxis.

\- Historial y favoritos de consultas.

\- Generación y ejecución asíncrona de consultas.

\- Validación de instrucciones SQL.

\- Confirmación explícita antes de ejecutar operaciones DML.

\- Visualización de resultados.

\- Exportación de resultados a CSV y JSON.

\- Servicios de importación desde CSV y JSON.



\### 2.3. Consideraciones y limitaciones



\- El historial de consultas es volátil y se pierde al cerrar la aplicación.

\- La interfaz recomienda un máximo de 10.000 filas para mantener un rendimiento adecuado.

\- Las credenciales almacenadas localmente en `conexiones.json` no cuentan actualmente con cifrado integrado.

\- SQLite presenta limitaciones de concurrencia para escrituras simultáneas.

\- Los archivos CSV se generan en UTF-8 sin BOM y utilizan la coma como separador.

\- Para visualizar correctamente acentos en Excel, se recomienda importar el archivo mediante la opción de datos desde texto/CSV y seleccionar UTF-8.



\## 3. User Personas



\### 3.1. Persona 1: Estudiante de Bases de Datos I/II



\*\*Perfil\*\*



| Atributo | Descripción |

|---|---|

| Rol | Estudiante de ingeniería o informática |

| Nivel técnico | Principiante a intermedio |

| Experiencia | Conocimientos básicos de SQL y bases de datos relacionales |

| Motor principal | SQLite |

| Entorno | Laboratorio universitario o computadora personal |

| Objetivo principal | Practicar consultas SQL y comprender el funcionamiento de una base de datos |



\*\*Objetivos y motivaciones\*\*



\- Aprender SQL mediante ejercicios prácticos.

\- Crear y consultar bases de datos sin una configuración compleja.

\- Visualizar los resultados de sus consultas.

\- Exportar datos para elaborar informes y tareas académicas.

\- Comprender las consecuencias de las operaciones de modificación y eliminación.



\*\*Necesidades\*\*



\- Una interfaz gráfica fácil de comprender.

\- Conexión sencilla a una base de datos local.

\- Mensajes de error claros y comprensibles.

\- Confirmaciones antes de ejecutar operaciones que puedan modificar datos.

\- Acceso rápido a las tablas y resultados.



\*\*Frustraciones y puntos de dolor\*\*



\- Dificultad para configurar conexiones JDBC cuando empieza a trabajar con motores cliente-servidor.

\- Temor a ejecutar accidentalmente un `DELETE` sin una condición `WHERE`.

\- Dificultad para interpretar errores SQL.

\- Pérdida del historial de consultas al cerrar la aplicación.

\- Problemas al visualizar caracteres acentuados en archivos CSV abiertos directamente en Excel.



\*\*Frase representativa\*\*



"Quiero practicar SQL sin tener que dedicar más tiempo a configurar la base de datos que a aprender."



\*\*Oportunidades de mejora\*\*



\- Incorporar ejemplos de consultas y bases de datos de práctica.

\- Mejorar la explicación de errores SQL.

\- Mostrar advertencias claras para operaciones destructivas.

\- Facilitar la revisión de las consultas antes de ejecutarlas.



\### 3.2. Persona 2: DBA junior



\*\*Perfil\*\*



| Atributo | Descripción |

|---|---|

| Rol | Administrador de bases de datos en etapa inicial |

| Nivel técnico | Intermedio |

| Experiencia | Conocimientos de SQL, conexiones y administración básica |

| Motores principales | MySQL y PostgreSQL |

| Entorno | Equipo de desarrollo o laboratorio técnico |

| Objetivo principal | Administrar conexiones, consultar información y realizar operaciones habituales |



\*\*Objetivos y motivaciones\*\*



\- Gestionar diferentes motores desde una sola aplicación.

\- Explorar esquemas y tablas.

\- Ejecutar consultas SQL con rapidez.

\- Modificar datos con un mecanismo de confirmación.

\- Exportar resultados para análisis o intercambio.



\*\*Necesidades\*\*



\- Configuración clara de host, puerto, usuario y base de datos.

\- Información comprensible sobre errores de conexión JDBC.

\- Acceso rápido al editor SQL y a los resultados.

\- Confirmación antes de ejecutar instrucciones DML.

\- Posibilidad de trabajar con conexiones SSL cuando el motor lo permita.



\*\*Frustraciones y puntos de dolor\*\*



\- Errores de conexión causados por parámetros JDBC incorrectos o servicios que no están disponibles.

\- Riesgo de ejecutar operaciones `UPDATE` o `DELETE` sobre registros no deseados.

\- Necesidad de revisar cuidadosamente las condiciones `WHERE`.

\- Pérdida del historial al cerrar la aplicación.

\- Preocupación por el almacenamiento local de contraseñas sin cifrado integrado.



\*\*Frase representativa\*\*



"Necesito administrar varias bases de datos desde un mismo lugar y evitar errores que puedan afectar información importante."



\*\*Oportunidades de mejora\*\*



\- Proporcionar mensajes de diagnóstico de conexión más específicos.

\- Incorporar una vista previa de las filas afectadas por operaciones DML.

\- Permitir recuperar el historial de consultas entre sesiones.

\- Incorporar un mecanismo seguro para almacenar credenciales.

\- Mejorar la información sobre el estado de las conexiones.



\### 3.3. Persona 3: Docente de laboratorio



\*\*Perfil\*\*



| Atributo | Descripción |

|---|---|

| Rol | Docente de Bases de Datos |

| Nivel técnico | Avanzado |

| Experiencia | Enseñanza de SQL y administración de bases de datos |

| Motores principales | SQLite, MySQL y PostgreSQL |

| Entorno | Laboratorio universitario |

| Objetivo principal | Facilitar prácticas y actividades de aprendizaje sobre bases de datos |



\*\*Objetivos y motivaciones\*\*



\- Preparar ejercicios prácticos de SQL.

\- Demostrar operaciones de consulta y modificación de datos.

\- Utilizar diferentes motores en actividades académicas.

\- Facilitar la visualización de resultados.

\- Compartir datos de ejemplo mediante archivos de intercambio.



\*\*Necesidades\*\*



\- Interfaz sencilla para explicar los conceptos durante una clase.

\- Compatibilidad con los motores utilizados en las prácticas.

\- Confirmaciones visibles para operaciones que modifican datos.

\- Exportación de resultados en formatos conocidos.

\- Procedimientos de configuración fáciles de reproducir en diferentes equipos.



\*\*Frustraciones y puntos de dolor\*\*



\- Tiempo perdido cuando los estudiantes no consiguen configurar correctamente sus conexiones JDBC.

\- Riesgo de que un estudiante elimine o modifique datos accidentalmente.

\- Diferencias de configuración entre equipos del laboratorio.

\- Problemas de codificación UTF-8 al compartir archivos CSV.

\- Dificultad para recuperar el trabajo de una sesión anterior cuando se pierde el historial.



\*\*Frase representativa\*\*



"Quiero que los estudiantes se concentren en aprender bases de datos y no en resolver problemas de configuración."



\*\*Oportunidades de mejora\*\*



\- Preparar configuraciones y bases de datos de ejemplo para las prácticas.

\- Incorporar guías contextuales para las operaciones más comunes.

\- Facilitar la distribución de ejercicios y conjuntos de datos.

\- Mejorar las advertencias de seguridad durante las prácticas.

\- Simplificar la preparación de entornos de laboratorio.



\## 4. User Journeys



Los siguientes recorridos describen las interacciones principales de cada escenario, los puntos de contacto con ChuspaDB, las emociones esperadas y las oportunidades de mejora.



\### 4.1. Journey 1: Primera conexión a SQLite



\*\*Persona principal:\*\* Estudiante de Bases de Datos I/II.



\*\*Objetivo:\*\* Abrir una base de datos SQLite local y ejecutar una primera consulta SQL.



\*\*Escenario:\*\* El estudiante inicia ChuspaDB por primera vez y necesita trabajar con una base de datos proporcionada para una práctica.



| Etapa | Acción del usuario | Punto de contacto | Pensamiento o emoción | Problema potencial |

|---|---|---|---|---|

| 1. Inicio | Abre ChuspaDB. | Ventana principal. | Curiosidad y expectativa. | No conoce todavía la distribución de la interfaz. |

| 2. Configuración | Selecciona la opción para crear una conexión. | Diálogo de nueva conexión. | Duda sobre los datos que debe introducir. | Confusión entre conexiones locales y conexiones a servidores. |

| 3. Selección del motor | Selecciona SQLite e indica el archivo local de la base de datos. | Formulario de conexión. | Alivio al no necesitar configurar un servidor. | No encuentra el archivo o selecciona una ruta incorrecta. |

| 4. Conexión | Confirma los datos e intenta conectarse. | Gestión de conexiones y mensajes de estado. | Expectativa de que la conexión funcione. | Archivo inexistente, inaccesible o configuración incorrecta. |

| 5. Exploración | Navega por los esquemas y tablas disponibles. | Panel lateral de conexiones. | Interés por conocer la estructura de la base de datos. | No identifica dónde se encuentran las tablas. |

| 6. Primera consulta | Escribe una consulta `SELECT` en el editor SQL y la ejecuta. | Panel del editor SQL. | Confianza al poder trabajar con SQL. | Error de sintaxis o consulta sobre una tabla inexistente. |

| 7. Resultados | Revisa las filas devueltas. | Panel de resultados y barra de estado. | Satisfacción al visualizar los datos. | Demasiadas filas pueden afectar la fluidez de la interfaz. |



\*\*Resultado esperado\*\*



El estudiante consigue conectarse a un archivo SQLite, explorar las tablas y ejecutar una consulta de lectura.



\*\*Puntos de dolor identificados\*\*



\- No comprender qué datos necesita una conexión.

\- No localizar el archivo SQLite.

\- No interpretar los errores de conexión.

\- No identificar rápidamente el editor y el panel de resultados.



\*\*Oportunidades de mejora\*\*



\- Incorporar una explicación breve de los campos de conexión.

\- Ofrecer ejemplos de rutas y archivos SQLite.

\- Mejorar los mensajes de error con posibles causas y soluciones.

\- Proporcionar una base de datos de ejemplo para la primera ejecución.

\- Facilitar el acceso a consultas de práctica.



\### 4.2. Journey 2: Ejecución de consultas y confirmación segura de DML



\*\*Persona principal:\*\* DBA junior.



\*\*Objetivo:\*\* Consultar información y modificar registros sin ejecutar accidentalmente una operación destructiva.



\*\*Escenario:\*\* El DBA junior necesita consultar una tabla y actualizar algunos registros de una base de datos MySQL o PostgreSQL.



| Etapa | Acción del usuario | Punto de contacto | Pensamiento o emoción | Problema potencial |

|---|---|---|---|---|

| 1. Conexión | Selecciona una conexión previamente configurada. | Panel de conexiones. | Confianza en el entorno de trabajo. | La conexión puede fallar por parámetros JDBC incorrectos o servidor no disponible. |

| 2. Exploración | Localiza la tabla que necesita consultar. | Árbol de conexiones y exploración de esquemas. | Concentración. | Dificultad para identificar la tabla o estructura correcta. |

| 3. Consulta | Escribe una instrucción `SELECT`. | Editor SQL. | Seguridad al consultar información. | Error de sintaxis o selección de datos incorrectos. |

| 4. Ejecución | Ejecuta la consulta. | Editor SQL y ejecutor asíncrono. | Expectativa de obtener resultados. | La consulta puede tardar o devolver demasiadas filas. |

| 5. Revisión | Analiza los resultados antes de modificar los datos. | Panel de resultados. | Precaución. | Puede no identificar correctamente los registros que desea modificar. |

| 6. Preparación DML | Escribe una instrucción `UPDATE` o `DELETE`, revisando sus condiciones. | Editor SQL. | Preocupación por las consecuencias de la operación. | Una condición `WHERE` incorrecta o ausente puede afectar más registros de los esperados. |

| 7. Confirmación | Ejecuta la instrucción y revisa el diálogo de confirmación DML. | `DialogoConfirmacionDML`. | Atención y cautela. | Confirmar sin revisar el contenido de la consulta. |

| 8. Resultado | Confirma o cancela la operación y revisa el estado de ejecución. | Diálogo DML, panel de resultados y barra de estado. | Alivio si la operación termina correctamente. | Un error SQL o de permisos puede impedir la operación. |



\*\*Resultado esperado\*\*



El DBA junior puede consultar datos y ejecutar operaciones DML después de recibir una solicitud explícita de confirmación.



\*\*Puntos de dolor identificados\*\*



\- Configuración JDBC incorrecta.

\- Incertidumbre sobre el alcance de una operación `DELETE`.

\- Temor a modificar registros equivocados.

\- Dificultad para interpretar errores SQL.

\- Necesidad de distinguir entre una operación de lectura y una operación que modifica datos.



\*\*Comportamiento actual de ChuspaDB\*\*



El flujo documentado utiliza `SqlValidator` para validar la consulta. Cuando identifica una operación DML, solicita confirmación mediante `DialogoConfirmacionDML`. La ejecución se realiza en segundo plano mediante `EjecutorQueryAsync` y el estado se comunica al usuario.



La confirmación explícita es una medida de protección, pero no sustituye la revisión de la consulta. El usuario debe verificar especialmente las condiciones `WHERE` antes de confirmar un `UPDATE` o `DELETE`.



\*\*Oportunidades de mejora\*\*



\- Mostrar una advertencia específica cuando una operación `UPDATE` o `DELETE` no incluya `WHERE`.

\- Permitir revisar la consulta completa dentro del diálogo de confirmación.

\- Incorporar una vista previa de los registros afectados cuando sea técnicamente posible.

\- Mostrar mensajes de error con información útil para corregir problemas JDBC y SQL.

\- Facilitar la consulta del historial durante la sesión.



\### 4.3. Journey 3: Exportación e importación de datos



\*\*Persona principal:\*\* Docente de laboratorio.



\*\*Objetivo:\*\* Exportar resultados de una consulta y utilizar archivos de datos para compartir o preparar actividades prácticas.



\*\*Escenario:\*\* El docente ejecuta una consulta para obtener información de una tabla, exporta los resultados a CSV y posteriormente utiliza un archivo CSV para incorporar datos a una tabla existente.



| Etapa | Acción del usuario | Punto de contacto | Pensamiento o emoción | Problema potencial |

|---|---|---|---|---|

| 1. Preparación | Abre una conexión y localiza la tabla necesaria. | Panel de conexiones y exploración de esquemas. | Concentración en preparar los datos. | Problemas de conexión o selección de tabla. |

| 2. Consulta | Ejecuta una instrucción `SELECT`. | Editor SQL. | Expectativa de obtener los registros. | Consulta incorrecta o resultado vacío. |

| 3. Revisión | Comprueba los encabezados y valores del resultado. | Panel de resultados. | Confianza si los datos son correctos. | Datos incompletos o cantidad elevada de filas. |

| 4. Exportación | Selecciona la opción de exportación y el formato CSV. | Panel de resultados y opciones de exportación. | Satisfacción al preparar un archivo reutilizable. | Selección de una ubicación incorrecta o archivo existente. |

| 5. Guardado | Selecciona la ubicación y confirma la generación del archivo. | Diálogo de selección de archivo. | Expectativa de que el archivo se guarde correctamente. | Error de escritura o permisos insuficientes. |

| 6. Verificación | Abre el archivo CSV y revisa los encabezados, separadores y caracteres especiales. | Archivo CSV y aplicación externa. | Preocupación por la integridad de los datos. | Acentos incorrectos al abrir directamente el archivo en Excel. |

| 7. Preparación de importación | Selecciona un archivo CSV con encabezados y columnas consistentes. | Flujo de importación. | Precaución antes de incorporar datos. | Encabezados vacíos, filas incompletas o codificación incorrecta. |

| 8. Importación | Selecciona la tabla de destino y ejecuta la importación. | Servicio de importación CSV. | Expectativa de incorporar los registros. | Errores de validación o restricciones de la base de datos. |

| 9. Verificación | Revisa el resultado de la importación y comprueba los registros incorporados. | Resultado de importación y exploración de tablas. | Satisfacción si los datos son correctos. | Algunas filas pueden fallar y requerir revisión. |



\*\*Resultado esperado\*\*



El docente obtiene un archivo CSV con los resultados de su consulta y puede utilizar un archivo CSV estructurado para incorporar registros a una tabla existente.



\*\*Puntos de dolor identificados\*\*



\- Problemas de visualización de caracteres acentuados por una selección incorrecta de codificación.

\- Confusión sobre el separador utilizado en CSV.

\- Archivos con encabezados vacíos o columnas inconsistentes.

\- Errores durante la inserción de registros.

\- Necesidad de identificar cuáles filas fueron insertadas y cuáles fallaron.



\*\*Comportamiento actual documentado\*\*



La exportación CSV sigue estos pasos:



1\. Ejecutar una consulta de lectura.

2\. Seleccionar la opción de exportación.

3\. Elegir la ubicación del archivo.

4\. Confirmar la exportación.



El CSV utiliza coma como separador, codificación UTF-8 sin BOM y saltos de línea `\\n`. Los valores que contienen comas, comillas o saltos de línea se encapsulan para conservar la estructura.



Cuando Excel muestra incorrectamente los acentos, la documentación recomienda utilizar \*\*Datos → Desde texto/CSV\*\* y seleccionar UTF-8.



Para la importación CSV se recomienda utilizar archivos con encabezados, cantidad consistente de columnas, codificación UTF-8 y sin filas incompletas.



El proyecto también contiene servicios `ImportadorCSV` e `ImportadorJSON`, así como un modelo `ImportacionResultado`. La documentación de usuario y la integración de estos servicios deben consultarse para confirmar las opciones disponibles en cada versión de la interfaz.



\*\*Oportunidades de mejora\*\*



\- Mostrar claramente la codificación y el separador utilizado.

\- Incorporar una vista previa del archivo antes de importar.

\- Validar encabezados y cantidad de columnas antes de iniciar la operación.

\- Presentar un resumen de filas insertadas y fallidas.

\- Mejorar los mensajes de error de importación.

\- Ofrecer instrucciones visibles para abrir correctamente archivos UTF-8 en Excel.



\## 5. Matriz de oportunidades de mejora



La siguiente matriz reúne oportunidades identificadas en los recorridos. Son propuestas de evolución, no funcionalidades que se afirmen como implementadas.



| Prioridad | Oportunidad | Persona beneficiada | Problema que aborda |

|---|---|---|---|

| Alta | Advertir sobre operaciones `DELETE` y `UPDATE` sin `WHERE`. | Estudiante y DBA junior | Riesgo de modificar o eliminar registros no deseados. |

| Alta | Mejorar los mensajes de diagnóstico de conexión JDBC. | Estudiante y DBA junior | Dificultad para identificar errores de conexión. |

| Alta | Incorporar vista previa y validación de archivos antes de importar. | Docente y DBA junior | Errores de estructura y contenido de archivos. |

| Media | Mejorar la orientación sobre codificación UTF-8. | Estudiante y docente | Problemas con caracteres acentuados. |

| Media | Persistir el historial de consultas entre sesiones. | Estudiante y DBA junior | Pérdida del trabajo al cerrar la aplicación. |

| Media | Facilitar bases de datos y ejercicios de ejemplo. | Estudiante y docente | Dificultad para comenzar una práctica. |

| Media | Mostrar un resumen detallado de resultados de importación. | Docente y DBA junior | Dificultad para identificar filas fallidas. |

| Media | Mejorar la protección de credenciales almacenadas. | DBA junior y docente | Riesgo de exposición de contraseñas locales. |



\## 6. Conclusiones



Los tres perfiles muestran necesidades diferentes, pero comparten la importancia de una interfaz comprensible, una conexión confiable y mecanismos que reduzcan errores durante el trabajo con bases de datos.



\- El estudiante necesita una experiencia de aprendizaje sencilla, especialmente durante su primera conexión y ejecución de consultas.

\- El DBA junior necesita herramientas para administrar conexiones y ejecutar SQL con mayor confianza y control.

\- El docente necesita recorridos reproducibles que permitan preparar ejercicios, demostrar funcionalidades y compartir datos.



Los recorridos también permiten identificar áreas relevantes para la evolución de ChuspaDB: configuración JDBC, prevención de operaciones DML accidentales, manejo de archivos UTF-8, importación de datos y persistencia del historial.



Este documento sirve como referencia funcional y de UX para priorizar mejoras futuras sin confundir las capacidades actualmente documentadas con las oportunidades de evolución del producto.



\## 7. Referencias internas



\- `README.md`: descripción, público objetivo, motores y uso rápido.

\- `docs/limitaciones.md`: restricciones de interfaz, historial, SQLite y exportación.

\- `docs/flujo-ejecucion-query.md`: validación, confirmación DML y ejecución de consultas.

\- `docs/seguridad-conexiones.md`: almacenamiento de conexiones y protección de credenciales.

\- `docs/exportacion.md`: formatos, codificación UTF-8, exportación e importación.

\- `docs/guia-nuevo-exportador.md`: integración de exportadores.

\- `docs/casos-de-uso.md`: casos de uso del sistema.

\- `docs/requerimientos.md`: requerimientos funcionales.

\- `docs/trazabilidad-mvp.md`: trazabilidad de funcionalidades.

\- `src/main/java/edu/sisinf/estante/servicio/ImportadorCSV.java`

\- `src/main/java/edu/sisinf/estante/servicio/ImportadorJSON.java`

\- `src/main/java/edu/sisinf/estante/modelo/ImportacionResultado.java`

\- `src/main/java/edu/sisinf/estante/controller/PanelResultadoQueryController.java`
