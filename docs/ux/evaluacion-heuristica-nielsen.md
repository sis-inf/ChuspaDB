\# Evaluación heurística de Nielsen de las vistas FXML de ChuspaDB



\## 1. Objetivo



Realizar una evaluación heurística de usabilidad de las nueve vistas FXML de ChuspaDB, utilizando las diez heurísticas de usabilidad propuestas por Jakob Nielsen.



La evaluación identifica problemas que pueden afectar la experiencia de estudiantes que utilizan la aplicación para administrar conexiones, escribir consultas SQL, consultar resultados y revisar información de sus bases de datos.



Se asigna una severidad de 0 a 4 a cada hallazgo y se proponen recomendaciones concretas para mejorar la interfaz.



\## 2. Alcance y metodología



La evaluación comprende las siguientes nueve vistas:



1\. `VentanaPrincipal.fxml`

2\. `DialogoNuevaConexion.fxml`

3\. `PanelArbolConexiones.fxml`

4\. `PanelEditorSQL.fxml`

5\. `PanelResultadoQuery.fxml`

6\. `PanelHistorial.fxml`

7\. `PanelEstadisticas.fxml`

8\. `PanelInfoTabla.fxml`

9\. `BarraEstado.fxml`



Se revisaron las estructuras FXML y los controladores Java correspondientes para identificar problemas de consistencia, retroalimentación, prevención de errores, facilidad de uso y recuperación ante fallos.



La evaluación es estática. No se afirma haber realizado pruebas con usuarios ni una inspección visual de la aplicación en ejecución.



\### Escala de severidad



| Valor | Clasificación | Descripción |

|---|---|---|

| 0 | Sin problema | No se identifica un problema de usabilidad. |

| 1 | Cosmético | Problema menor que no requiere corrección urgente. |

| 2 | Menor | Problema que puede generar cierta dificultad al usuario. |

| 3 | Mayor | Problema que afecta significativamente una tarea. |

| 4 | Crítico | Problema que puede impedir completar una tarea importante. |



\## 3. Evaluación de las diez heurísticas



\### H1. Visibilidad del estado del sistema



\*\*Descripción:\*\* El sistema debe mantener informado al usuario sobre lo que está ocurriendo mediante retroalimentación adecuada y oportuna.



\*\*Vistas relacionadas:\*\*

\- `DialogoNuevaConexion.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelResultadoQuery.fxml`

\- `BarraEstado.fxml`



\*\*Hallazgo H1-01 — Severidad 2: Retroalimentación distribuida entre diferentes componentes.\*\*



El editor SQL dispone de un indicador de progreso y una etiqueta de conexión activa. El panel de resultados presenta el estado de la consulta y la barra inferior dispone de etiquetas para conexión, tiempo, filas y mensajes.



Aunque existen mecanismos de retroalimentación, la información de una misma operación puede aparecer en diferentes zonas de la interfaz, dificultando identificar rápidamente su estado.



\*\*Recomendación:\*\*

\- Mantener un mensaje principal y consistente para cada operación.

\- Diferenciar claramente los estados de procesamiento, éxito y error.

\- Evitar mensajes contradictorios entre el editor, los resultados y la barra de estado.



\### H2. Correspondencia entre el sistema y el mundo real



\*\*Descripción:\*\* El sistema debe utilizar conceptos, palabras y convenciones familiares para los usuarios.



\*\*Vistas relacionadas:\*\*

\- `DialogoNuevaConexion.fxml`

\- `PanelInfoTabla.fxml`

\- `PanelEstadisticas.fxml`

\- `PanelArbolConexiones.fxml`



\*\*Hallazgo H2-01 — Severidad 2: Mezcla de terminología en español e inglés.\*\*



En las vistas se utilizan etiquetas como `Password`, `Nullable` y `Default`, mientras que el resto de la interfaz emplea principalmente español.



Esta inconsistencia puede dificultar la comprensión de los estudiantes que todavía están familiarizándose con los conceptos de bases de datos.



\*\*Recomendación:\*\*

\- Utilizar etiquetas uniformes en español.

\- Sustituir `Password` por `Contraseña`.

\- Sustituir `Nullable` por `Permite nulos`.

\- Sustituir `Default` por `Valor predeterminado`.

\- Mantener los términos técnicos SQL cuando sean necesarios, acompañándolos de una explicación cuando corresponda.



\### H3. Control y libertad del usuario



\*\*Descripción:\*\* Los usuarios deben poder cancelar acciones y recuperarse fácilmente de operaciones no deseadas.



\*\*Vistas relacionadas:\*\*

\- `DialogoNuevaConexion.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelHistorial.fxml`

\- `PanelResultadoQuery.fxml`



\*\*Hallazgo H3-01 — Severidad 2: Operaciones de limpieza sin mecanismo de recuperación visible.\*\*



El editor SQL dispone de un botón `Limpiar` y el historial también permite limpiar sus registros. En las estructuras revisadas no se observa un mecanismo de deshacer asociado a estas operaciones.



La pérdida accidental de una consulta escrita o del historial puede generar inconvenientes durante una práctica académica.



\*\*Recomendación:\*\*

\- Incorporar confirmación antes de limpiar el historial.

\- Considerar una opción para recuperar el contenido anterior del editor.

\- Permitir cancelar las operaciones que todavía no hayan comenzado a ejecutarse.



\### H4. Consistencia y estándares



\*\*Descripción:\*\* Los elementos y acciones similares deben mantener una presentación y un comportamiento coherentes.



\*\*Vistas relacionadas:\*\*

\- `PanelArbolConexiones.fxml`

\- `DialogoNuevaConexion.fxml`

\- `PanelInfoTabla.fxml`

\- `PanelResultadoQuery.fxml`



\*\*Hallazgo H4-01 — Severidad 2: Inconsistencia en la presentación de controles y etiquetas.\*\*



El árbol de conexiones utiliza botones representados únicamente mediante los símbolos `+`, `↺` y `−`. Por otra parte, otras vistas emplean botones con descripciones textuales.



También existen diferencias terminológicas entre los campos de conexión y las columnas de información de tablas.



\*\*Recomendación:\*\*

\- Mantener criterios uniformes para nombrar acciones.

\- Incorporar etiquetas emergentes o descripciones accesibles a los botones representados mediante iconos.

\- Unificar los textos y estilos de los controles de toda la aplicación.



\### H5. Prevención de errores



\*\*Descripción:\*\* Es preferible prevenir los problemas antes de que ocurran que mostrar mensajes después de que el usuario cometa un error.



\*\*Vistas relacionadas:\*\*

\- `DialogoNuevaConexion.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelArbolConexiones.fxml`



\*\*Hallazgo H5-01 — Severidad 4: Incompatibilidad entre el diálogo FXML y su controlador.\*\*



El controlador `DialogoNuevaConexionController` declara e inicializa el componente `checkBoxSSL`. Sin embargo, el archivo `DialogoNuevaConexion.fxml` no contiene un control `CheckBox` con ese identificador.



Durante la inicialización se ejecuta `actualizarCamposSegunMotor()`, que intenta llamar a `checkBoxSSL.setDisable(esSqlite)`. Si el componente no es inyectado por FXMLLoader, la referencia permanece nula y puede producirse un `NullPointerException`.



Esto puede impedir que el diálogo de creación de conexiones se abra correctamente.



\*\*Recomendación:\*\*

\- Incorporar el `CheckBox` correspondiente al FXML con `fx:id="checkBoxSSL"`.

\- Añadir una etiqueta descriptiva, por ejemplo, `Usar conexión SSL`.

\- Verificar que todos los campos `@FXML` utilizados durante `initialize()` estén presentes en la vista.

\- Incorporar pruebas de carga de los archivos FXML para detectar futuras inconsistencias.



\*\*Hallazgo H5-02 — Severidad 1: Acciones destructivas requieren una señal clara.\*\*



El controlador del editor contempla una confirmación para consultas destructivas, lo cual constituye una medida positiva de prevención. Sin embargo, es importante mantener una advertencia comprensible para los usuarios antes de ejecutar operaciones que puedan modificar o eliminar información.



\*\*Recomendación:\*\*

\- Mantener la confirmación de operaciones destructivas.

\- Describir claramente el tipo de operación que se va a ejecutar.

\- Diferenciar visualmente las acciones de lectura de las operaciones que modifican datos.



\### H6. Reconocimiento antes que recuerdo



\*\*Descripción:\*\* El usuario no debería tener que recordar información de una pantalla para utilizar correctamente otra.



\*\*Vistas relacionadas:\*\*

\- `PanelArbolConexiones.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelResultadoQuery.fxml`

\- `PanelInfoTabla.fxml`



\*\*Hallazgo H6-01 — Severidad 2: Botones de acciones del árbol sin descripción textual.\*\*



Los botones de nueva conexión, refrescar y eliminar se identifican mediante símbolos. El usuario debe recordar o deducir qué acción representa cada símbolo.



\*\*Recomendación:\*\*

\- Añadir `tooltip` descriptivos.

\- Incorporar nombres accesibles para lectores de pantalla.

\- Utilizar iconos acompañados de etiquetas cuando el espacio lo permita.



\*\*Hallazgo H6-02 — Severidad 1: Información contextual insuficiente en tablas.\*\*



La vista de información de tablas presenta las columnas Nombre, Tipo, Nullable y Default. Aunque los encabezados identifican los datos, algunas denominaciones pueden no ser claras para estudiantes principiantes.



\*\*Recomendación:\*\*

\- Utilizar encabezados descriptivos en español.

\- Añadir explicaciones contextuales cuando sea necesario.

\- Mantener visible el nombre de la tabla seleccionada.



\### H7. Flexibilidad y eficiencia de uso



\*\*Descripción:\*\* El sistema debe ofrecer mecanismos que permitan realizar tareas frecuentes de forma eficiente, tanto para principiantes como para usuarios experimentados.



\*\*Vistas relacionadas:\*\*

\- `PanelEditorSQL.fxml`

\- `PanelResultadoQuery.fxml`

\- `PanelArbolConexiones.fxml`



\*\*Hallazgo H7-01 — Severidad 1: Funcionalidades eficientes poco visibles.\*\*



El editor SQL permite ejecutar consultas mediante `Ctrl+Enter`, y el controlador implementa paginación de resultados con tamaños de 50, 100 y 500 filas. Son mecanismos útiles, pero no todos tienen la misma visibilidad desde la estructura inicial del FXML.



\*\*Recomendación:\*\*

\- Mantener visible el atajo de teclado en el botón de ejecución.

\- Mostrar claramente los controles de paginación.

\- Proporcionar información sobre la página actual y la cantidad de resultados.

\- Considerar atajos adicionales para acciones frecuentes.



\### H8. Diseño estético y minimalista



\*\*Descripción:\*\* La interfaz debe mostrar únicamente información relevante y evitar elementos innecesarios que distraigan al usuario.



\*\*Vistas relacionadas:\*\*

\- `VentanaPrincipal.fxml`

\- `PanelEstadisticas.fxml`

\- `BarraEstado.fxml`

\- `PanelResultadoQuery.fxml`



\*\*Hallazgo H8-01 — Severidad 1: Distribución de información que puede competir por la atención.\*\*



La ventana principal organiza el árbol de conexiones, el editor, los resultados y las estadísticas en diferentes regiones. Esta distribución permite acceder a varias funciones, pero requiere cuidar el espacio disponible para las tareas principales.



\*\*Recomendación:\*\*

\- Priorizar el espacio del editor SQL y de los resultados.

\- Permitir ajustar las divisiones de los paneles.

\- Evitar que las estadísticas reduzcan excesivamente el área de trabajo.

\- Mantener los mensajes de estado breves y legibles.



\### H9. Ayudar a los usuarios a reconocer, diagnosticar y recuperarse de errores



\*\*Descripción:\*\* Los mensajes de error deben expresarse en lenguaje comprensible, identificar el problema y proponer una solución.



\*\*Vistas relacionadas:\*\*

\- `DialogoNuevaConexion.fxml`

\- `PanelArbolConexiones.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelResultadoQuery.fxml`

\- `BarraEstado.fxml`



\*\*Hallazgo H9-01 — Severidad 2: Algunos errores pueden presentar información técnica difícil de interpretar.\*\*



Los controladores clasifican errores de conexión y errores SQL, e incluso incorporan información como SQLState y códigos del controlador JDBC.



Esta información es útil para diagnóstico técnico, pero puede resultar insuficiente para un estudiante que necesita saber cómo corregir el problema.



\*\*Recomendación:\*\*

\- Presentar primero una descripción sencilla del error.

\- Explicar posibles causas.

\- Proponer una acción de recuperación.

\- Mantener los detalles técnicos disponibles como información complementaria.



\### H10. Ayuda y documentación



\*\*Descripción:\*\* Cuando sea necesario, el sistema debe proporcionar documentación y asistencia contextual para que el usuario pueda completar sus tareas.



\*\*Vistas relacionadas:\*\*

\- `VentanaPrincipal.fxml`

\- `DialogoNuevaConexion.fxml`

\- `PanelEditorSQL.fxml`

\- `PanelArbolConexiones.fxml`



\*\*Hallazgo H10-01 — Severidad 2: Ayuda contextual limitada en las vistas.\*\*



La ventana principal dispone de un menú `Ayuda` con la opción `Acerca de`, pero la estructura revisada no muestra opciones de ayuda contextual para las operaciones de conexión, escritura SQL o exploración de tablas.



\*\*Recomendación:\*\*

\- Incorporar una guía breve para configurar conexiones.

\- Añadir explicaciones de los controles principales.

\- Documentar el atajo `Ctrl+Enter`.

\- Proporcionar ejemplos básicos de consultas SQL.

\- Facilitar el acceso a la documentación del proyecto.



\## 4. Resumen de hallazgos por vista



| Vista FXML | Heurísticas relacionadas | Problemas identificados |

|---|---|---|

| `VentanaPrincipal.fxml` | H8, H10 | Distribución del espacio de trabajo y ayuda contextual limitada. |

| `DialogoNuevaConexion.fxml` | H1, H2, H3, H5, H9, H10 | Incompatibilidad del control SSL, terminología y orientación al usuario. |

| `PanelArbolConexiones.fxml` | H4, H6, H7, H9, H10 | Botones con símbolos sin descripciones visibles y necesidad de mayor orientación. |

| `PanelEditorSQL.fxml` | H1, H3, H5, H7, H9, H10 | Recuperación del contenido, prevención y ayuda contextual. |

| `PanelResultadoQuery.fxml` | H1, H3, H4, H6, H7, H8, H9 | Visibilidad de resultados, paginación y mensajes de error. |

| `PanelHistorial.fxml` | H3, H4, H6 | Limpieza del historial y recuperación de registros. |

| `PanelEstadisticas.fxml` | H2, H8 | Terminología y presentación de información. |

| `PanelInfoTabla.fxml` | H2, H6, H8 | Claridad de encabezados y presentación de metadatos. |

| `BarraEstado.fxml` | H1, H4, H8, H9 | Claridad y consistencia de los mensajes de estado. |



\## 5. Los cinco hallazgos más críticos para la experiencia estudiantil



Se priorizan los siguientes problemas considerando su severidad y el impacto que pueden tener sobre las tareas habituales de los estudiantes.



| Prioridad | Hallazgo | Severidad | Impacto |

|---|---|---:|---|

| 1 | Incompatibilidad del control SSL entre FXML y controlador | 4 | Puede impedir abrir el diálogo de nueva conexión. |

| 2 | Mensajes de error con información técnica poco comprensible | 2 | Dificulta identificar y corregir errores de conexión o SQL. |

| 3 | Botones del árbol identificados solamente mediante símbolos | 2 | Puede provocar confusión al administrar conexiones. |

| 4 | Falta de mecanismos visibles para recuperar contenido eliminado | 2 | Puede ocasionar pérdida de consultas o historial. |

| 5 | Terminología técnica mezclada entre español e inglés | 2 | Aumenta la dificultad de comprensión para principiantes. |



\## 6. Plan de mejoras recomendado



\### Prioridad alta



1\. Corregir la incompatibilidad del `CheckBox` SSL entre FXML y controlador.

2\. Incorporar pruebas automatizadas que verifiquen la carga de las nueve vistas.

3\. Mejorar los mensajes de error para que incluyan una explicación y una posible solución.



\### Prioridad media



4\. Incorporar descripciones accesibles y tooltips a los botones representados mediante símbolos.

5\. Unificar las etiquetas y la terminología de la interfaz.

6\. Mejorar la recuperación de consultas y la protección frente a acciones de limpieza accidentales.



\### Prioridad baja



7\. Revisar la distribución de los paneles para priorizar el editor y los resultados.

8\. Mejorar las explicaciones contextuales de las estadísticas y los metadatos.

9\. Ampliar la ayuda disponible desde el menú principal.



\## 7. Conclusión



La evaluación heurística de las nueve vistas FXML de ChuspaDB muestra que la aplicación cuenta con mecanismos útiles para ejecutar consultas SQL, consultar resultados, administrar conexiones y visualizar información de sesión.



Sin embargo, se identifican oportunidades de mejora relacionadas con la consistencia de la interfaz, la comprensión de los controles, la recuperación ante errores y la ayuda contextual.



El hallazgo de mayor severidad corresponde a la incompatibilidad entre el control SSL declarado en `DialogoNuevaConexionController` y su ausencia en `DialogoNuevaConexion.fxml`, que puede impedir la inicialización del diálogo de conexión.



La corrección de este problema, junto con las mejoras de retroalimentación y accesibilidad propuestas, contribuirá a que ChuspaDB sea más comprensible, consistente y fácil de utilizar durante las prácticas académicas.



\---



\*\*Alcance de la evaluación:\*\* análisis estático de los nueve archivos FXML y sus controladores disponibles. Las recomendaciones deben validarse posteriormente mediante pruebas de ejecución y evaluación con usuarios.
