\# Benchmarking competitivo de ChuspaDB



\## 1. Objetivo



Este documento compara ChuspaDB con cuatro clientes SQL consolidados: DBeaver Community, DataGrip, HeidiSQL y pgAdmin.



El propósito es identificar la propuesta de valor de ChuspaDB, reconocer sus ventajas para el entorno académico y detectar oportunidades de mejora para futuras versiones.



La comparación considera los siguientes criterios:



\- Consumo de memoria RAM.

\- Facilidad de uso en el aula.

\- Disponibilidad de modo portable.

\- Seguridad durante operaciones DML.

\- Soporte para múltiples motores de bases de datos.

\- Brechas funcionales y oportunidades de mejora.



\## 2. Alcance y metodología



El análisis se basa en:



1\. Revisión del README y de la implementación documentada de ChuspaDB.

2\. Revisión de documentación oficial de los cuatro productos comparados.

3\. Comparación cualitativa de funcionalidades y requisitos publicados.

4\. Identificación de brechas a partir de las limitaciones conocidas del proyecto.



\*\*Limitación metodológica sobre memoria:\*\* no se dispone de mediciones ejecutadas bajo un entorno común para los cinco productos. Por tanto, no se asignan cifras estimadas de consumo de RAM ni se presentan requisitos mínimos como si fueran consumo real durante la ejecución.



Para obtener resultados cuantitativos sería necesario ejecutar pruebas controladas con el mismo equipo, sistema operativo, conexiones, volumen de datos y operaciones.



\## 3. Productos evaluados



\### 3.1. ChuspaDB



Aplicación de escritorio desarrollada en Java y JavaFX, orientada a estudiantes de ingeniería, administradores de bases de datos y desarrolladores.



Características verificadas:



\- Soporte para MySQL, PostgreSQL y SQLite.

\- Editor SQL con resaltado de sintaxis.

\- Historial y favoritos de consultas.

\- Generador de SQL.

\- Validación y confirmación de operaciones DML.

\- Ejecución asíncrona de consultas.

\- Exportación de resultados a CSV y JSON.

\- Modo portable mediante `portable.flag`.



\### 3.2. DBeaver Community



Cliente de bases de datos de escritorio, gratuito y de código abierto. Ofrece conectividad mediante controladores y soporte para numerosos sistemas relacionales y no relacionales.



Destaca por su amplia compatibilidad, administración de conexiones, exploración de estructuras y herramientas para trabajar con datos.



\### 3.3. DataGrip



IDE de bases de datos desarrollado por JetBrains. Proporciona herramientas de edición SQL, navegación, análisis y soporte para múltiples sistemas de bases de datos.



Está orientado a flujos de trabajo profesionales y dispone de funcionalidades avanzadas para el desarrollo y mantenimiento de consultas.



\### 3.4. HeidiSQL



Cliente de bases de datos de escritorio que permite conectarse a diferentes servidores y administrar datos, estructuras y consultas.



Destaca por ofrecer una distribución portable para Windows y por su enfoque práctico en la administración de bases de datos.



\### 3.5. pgAdmin



Herramienta de administración de PostgreSQL. Ofrece administración de servidores, exploración de objetos, ejecución de consultas SQL y visualización de resultados.



Dispone de una aplicación de escritorio que utiliza un servidor web local para presentar su interfaz.



\## 4. Tabla comparativa



| Criterio | ChuspaDB | DBeaver Community | DataGrip | HeidiSQL | pgAdmin |

|---|---|---|---|---|---|

| Consumo de RAM | Sin medición publicada. Los resultados se cargan en memoria. | Sin medición comparable publicada. | Requisito oficial: 8 GB de RAM total y 3 GB disponibles para procesos del IDE. No equivale al consumo medido. | Sin medición comparable publicada. | Sin medición comparable publicada. Su documentación indica que, al ser una aplicación web incluso en escritorio, puede consumir más CPU y memoria que una aplicación nativa tradicional. |

| Facilidad de uso en aula | Orientación académica y flujo de trabajo simplificado. | Interfaz amplia con numerosas herramientas y opciones. | IDE profesional con funcionalidades avanzadas. | Interfaz práctica para administración de bases de datos. | Orientación específica a administración de PostgreSQL. |

| Modo portable | Sí. Usa `portable.flag` junto al JAR para almacenar los datos de aplicación junto al ejecutable. | Distribución ZIP y posibilidad de configurar una ubicación personalizada del workspace; los datos normalmente se guardan aparte. | Distribución ZIP en Windows y posibilidad de cambiar las ubicaciones de configuración y datos. | Sí. Dispone de distribución portable y archivos de configuración portable. | No se identificó una distribución portable equivalente en la documentación consultada; dispone de instalación de escritorio. |

| Seguridad DML | Confirmación explícita mediante un diálogo antes de ejecutar operaciones DML. | Dispone de herramientas de ejecución y edición de datos; no se equipara aquí su comportamiento de confirmación con el flujo explícito de ChuspaDB. | Dispone de herramientas de edición y ejecución SQL; no se equipara aquí su comportamiento de confirmación con el flujo explícito de ChuspaDB. | Permite ejecutar y modificar datos; no se verificó un flujo equivalente de confirmación explícita para todas las operaciones DML. | Permite ejecutar SQL y editar resultados actualizables; no se verificó un flujo equivalente al diálogo explícito de ChuspaDB. |

| Soporte multi-motor | MySQL, PostgreSQL y SQLite. | Amplio soporte de bases de datos relacionales y no relacionales mediante controladores. | Amplio soporte de bases de datos relacionales y no relacionales. | MySQL, MariaDB, PostgreSQL, Microsoft SQL Server, Interbase y Firebird, entre otros. | Especializado en PostgreSQL y EDB Advanced Server. |

| Enfoque principal | Aprendizaje y administración básica de bases de datos. | Administración y desarrollo de bases de datos en distintos entornos. | Desarrollo SQL y administración profesional. | Administración de servidores y datos. | Administración de PostgreSQL. |



\*\*Interpretación de la comparación:\*\*



\- ChuspaDB destaca por su enfoque académico, su simplicidad y la confirmación explícita de operaciones DML.

\- DBeaver Community y DataGrip ofrecen una compatibilidad más amplia con distintos motores.

\- HeidiSQL constituye un competidor relevante en cuanto a portabilidad.

\- pgAdmin ofrece herramientas especializadas para PostgreSQL.

\- No existen mediciones homogéneas de RAM suficientes para afirmar que ChuspaDB consume menos memoria que todos sus competidores.



\## 5. Diferenciadores de ChuspaDB



\### 5.1. Simplicidad académica



ChuspaDB está dirigido expresamente a estudiantes de ingeniería y usuarios que necesitan aprender a explorar y administrar bases de datos.



Su interfaz JavaFX reúne en una misma aplicación las operaciones habituales de conexión, navegación, ejecución SQL y visualización de resultados.



Esta orientación permite plantear una experiencia centrada en las prácticas académicas, sin intentar reproducir toda la complejidad de una herramienta profesional.



\*\*Oportunidad:\*\* fortalecer los recorridos guiados, los mensajes educativos y los ejemplos de consultas para facilitar el aprendizaje.



\### 5.2. Modo portable



ChuspaDB permite activar su modo portable mediante un archivo vacío llamado `portable.flag`, colocado junto al archivo `.jar`.



En ese modo, la carpeta de datos de la aplicación se crea junto al ejecutable, en lugar de utilizar el directorio del usuario.



Esto facilita distribuir la aplicación en laboratorios, unidades USB y equipos compartidos.



\*\*Consideración:\*\* los registros de Logback continúan guardándose en el directorio del usuario, por lo que el comportamiento portable no abarca todavía todos los archivos de la aplicación.



\### 5.3. Confirmación DML explícita



ChuspaDB incorpora `DialogoConfirmacionDML`, que solicita confirmación antes de ejecutar operaciones DML.



También contempla una validación especial para instrucciones `UPDATE` y `DELETE` que no incluyen una cláusula `WHERE`.



Esta característica es especialmente relevante en el aula, donde un estudiante puede ejecutar accidentalmente una instrucción que modifique o elimine una gran cantidad de registros.



El objetivo es fomentar una ejecución consciente de las consultas y reducir errores durante las prácticas.



\## 6. Brechas prioritarias



Se identifican las siguientes oportunidades de mejora, ordenadas según su impacto potencial en seguridad, experiencia académica y capacidad de crecimiento.



| Prioridad | Brecha identificada | Impacto | Recomendación |

|---|---|---|---|

| P1 - Crítica | Contraseñas almacenadas en texto plano en `conexiones.json`. | Exposición de credenciales si alguien obtiene acceso al archivo. | Incorporar almacenamiento seguro de credenciales mediante mecanismos protegidos del sistema operativo o cifrado adecuado. |

| P1 - Alta | Resultados de consultas cargados completamente en memoria. | Consultas con grandes volúmenes de filas pueden elevar significativamente el consumo de RAM. | Implementar carga paginada, lectura incremental y límites configurables de resultados. |

| P1 - Alta | Historial de consultas volátil. | Se pierden las consultas ejecutadas al cerrar la aplicación. | Incorporar persistencia del historial y mecanismos para recuperar consultas anteriores. |

| P2 - Media | Compatibilidad limitada a tres motores. | Reduce las posibilidades de utilizar ChuspaDB en cursos con otros sistemas de bases de datos. | Evaluar soporte para MariaDB, SQL Server y otros motores según las necesidades académicas. |

| P2 - Media | Experiencia educativa todavía ampliable. | Los estudiantes principiantes pueden necesitar orientación adicional al ejecutar consultas y analizar errores. | Añadir tutoriales integrados, ejemplos SQL, explicaciones de errores y recorridos guiados. |

| P2 - Media | Alcance parcial del modo portable. | Los registros de aplicación siguen almacenándose en el directorio del usuario. | Unificar la ubicación de los archivos de configuración, datos y registros cuando el modo portable esté activo. |

| P3 - Baja | Falta de un benchmark de rendimiento reproducible. | No permite demostrar objetivamente las ventajas de consumo de recursos. | Crear pruebas de rendimiento con escenarios y equipos de referencia documentados. |



\## 7. Plan de mejora propuesto



Se propone el siguiente orden de implementación:



\### Corto plazo



1\. Diseñar una solución de almacenamiento seguro de credenciales.

2\. Incorporar límites de resultados y mejorar la gestión de memoria.

3\. Persistir el historial de consultas.



\### Mediano plazo



4\. Mejorar los recursos de aprendizaje integrados en la interfaz.

5\. Completar el comportamiento portable de los registros.

6\. Evaluar nuevos motores de bases de datos.



\### Largo plazo



7\. Desarrollar pruebas comparativas de rendimiento.

8\. Evaluar la incorporación de funcionalidades avanzadas de administración según la demanda de los usuarios.



\## 8. Conclusiones



El análisis muestra que ChuspaDB tiene una propuesta de valor diferenciada frente a los clientes SQL consolidados.



Su principal fortaleza no consiste en competir con DBeaver o DataGrip en cantidad de motores o funcionalidades avanzadas, sino en ofrecer una herramienta más enfocada en las necesidades de aprendizaje y prácticas académicas.



El modo portable y la confirmación explícita de operaciones DML representan características útiles para los laboratorios y los entornos educativos.



Sin embargo, existen oportunidades de mejora importantes relacionadas con la protección de credenciales, el consumo de memoria en consultas grandes y la persistencia del historial.



La evolución de estas áreas permitirá fortalecer la aplicación sin perder su orientación académica.



\## 9. Referencias



\### Documentación del proyecto



\- `README.md`

\- `docs/guia-despliegue-portable.md`

\- `docs/seguridad-conexiones.md`

\- `docs/cifrado-passwords.md`

\- `docs/rendimiento.md`

\- `docs/limitaciones.md`

\- `docs/flujo-ejecucion-query.md`



\### Documentación oficial de los competidores



\*\*DBeaver Community\*\*

\- \[Página oficial de DBeaver Community](https://dbeaver.com/edition/community/)

\- \[Controladores y bases de datos compatibles](https://dbeaver.com/docs/dbeaver/Database-drivers/)

\- \[Ubicación del workspace](https://dbeaver.com/docs/dbeaver/Workspace-Location/)



\*\*DataGrip\*\*

\- \[Bases de datos compatibles](https://www.jetbrains.com/help/datagrip/managing-data-sources.html)

\- \[Requisitos de instalación](https://www.jetbrains.com/help/datagrip/installation-guide.html)

\- \[Directorios de configuración y datos](https://www.jetbrains.com/help/datagrip/directories-used-by-the-ide-to-store-settings-caches-plugins-and-logs.html)



\*\*HeidiSQL\*\*

\- \[Descargas y versión portable](https://www.heidisql.com/download.php)

\- \[Documentación sobre el modo portable](https://www.heidisql.com/help.php?place=installer)

\- \[Repositorio oficial del proyecto](https://github.com/heidisql/heidisql)



\*\*pgAdmin\*\*

\- \[Documentación oficial de pgAdmin](https://www.pgadmin.org/docs/pgadmin4/latest/)

\- \[Herramienta de consultas SQL](https://www.pgadmin.org/docs/pgadmin4/latest/query\_tool.html)

\- \[Despliegue de escritorio](https://www.pgadmin.org/docs/pgadmin4/latest/desktop\_deployment.html)

\- \[Preguntas frecuentes y rendimiento](https://www.pgadmin.org/faq/)



\---



\*\*Nota metodológica:\*\* las características descritas corresponden a la documentación consultada y al estado documentado de ChuspaDB. Las valoraciones de facilidad de uso y adecuación académica son cualitativas. Las cifras de requisitos de hardware no deben interpretarse como mediciones reales de consumo de RAM.
