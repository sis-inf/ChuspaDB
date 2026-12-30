# Manual de Usuario de ChuspaDB

> Guía práctica para instalar ChuspaDB, conectarte a una base de datos y trabajar con tus datos de forma segura.

![Imagen de referencia del proyecto ChuspaDB](../img/screenshot.png)

## Bienvenido a ChuspaDB

ChuspaDB es una aplicación de escritorio para conectarse a bases de datos **SQLite**, **MySQL** y **PostgreSQL**. Permite explorar tablas, escribir y ejecutar consultas, revisar resultados, guardar consultas frecuentes e intercambiar datos mediante archivos.

Este manual está dirigido a estudiantes, administradores de bases de datos y cualquier persona que necesite trabajar con información sin conocer los detalles internos de la aplicación.

## Cómo utilizar este manual

- Si es tu primera vez con ChuspaDB, comienza por el [capítulo 1](01-instalacion-y-modo-portable/README.md) y sigue los capítulos en orden.
- Si ya tienes la aplicación instalada, ve directamente al capítulo que necesites desde la tabla de contenidos.
- Antes de modificar o eliminar datos, revisa las recomendaciones del [capítulo 7](07-operaciones-dml-y-confirmacion-segura/README.md) y asegúrate de contar con un respaldo actualizado.
- Si aparece un error o tienes una duda, consulta el [capítulo 14](14-solucion-de-problemas-y-faq/README.md).

## Guía de lectura por perfil

### Primer uso con SQLite

Esta ruta es recomendada si quieres aprender o practicar con una base de datos local, sin instalar ni configurar un servidor.

1. **Prepara y abre la aplicación:** [Instalación, primer inicio y modo portable](01-instalacion-y-modo-portable/README.md).
2. **Reconoce las zonas de la ventana:** [Interfaz principal y paneles](02-interfaz-principal-y-paneles/README.md).
3. **Crea o abre tu base de datos local:** [Gestión de conexiones SQLite](03-gestion-de-conexiones-sqlite/README.md).
4. **Explora las tablas y consulta información:** [Explorador de esquemas y tablas](05-explorador-de-esquemas-y-tablas/README.md) y [Editor SQL y consultas SELECT](06-editor-sql-y-consultas-select/README.md).
5. **Revisa los resultados:** [Visor de resultados y estadísticas](08-visor-de-resultados-y-estadisticas/README.md).
6. **Guarda o comparte la información:** [Exportación a CSV, JSON y Excel](11-exportacion-csv-json-excel/README.md).

Cuando necesites modificar datos, continúa con [Operaciones DML y confirmación segura](07-operaciones-dml-y-confirmacion-segura/README.md).

### Administración de MySQL o PostgreSQL

Esta ruta está pensada para quienes administran bases de datos alojadas en un servidor local o remoto.

1. **Comprueba la instalación y conoce la interfaz:** capítulos [1](01-instalacion-y-modo-portable/README.md) y [2](02-interfaz-principal-y-paneles/README.md).
2. **Configura el acceso al servidor:** [Gestión de conexiones MySQL y PostgreSQL](04-gestion-de-conexiones-mysql-postgresql/README.md).
3. **Examina la estructura de la base de datos:** [Explorador de esquemas y tablas](05-explorador-de-esquemas-y-tablas/README.md).
4. **Ejecuta consultas y revisa su comportamiento:** capítulos [6](06-editor-sql-y-consultas-select/README.md), [7](07-operaciones-dml-y-confirmacion-segura/README.md) y [8](08-visor-de-resultados-y-estadisticas/README.md).
5. **Reutiliza tu trabajo:** [Historial de consultas y favoritos](09-historial-y-favoritos/README.md).
6. **Gestiona e intercambia datos:** capítulos [10](10-generadores-sql-y-create-table/README.md), [11](11-exportacion-csv-json-excel/README.md) y [12](12-importacion-csv-json/README.md).
7. **Personaliza la aplicación y protege tu perfil:** [Atajos, temas y personalización](13-atajos-temas-y-personalizacion/README.md).

> Trabaja con permisos limitados siempre que sea posible y prueba primero las consultas que modifican datos en un entorno de prueba.

## Requisitos rápidos

| Requisito | Indicación |
| --- | --- |
| Sistema operativo | Windows 10/11 o una distribución de Linux compatible. |
| Java | JDK 17 o superior. |
| Maven | Maven 3.8 o superior si ejecutas ChuspaDB desde el código fuente. No es necesario para usar un ejecutable ya preparado. |
| Equipo | Al menos 2 núcleos de procesador y 4 GB de memoria RAM. |
| Pantalla | Resolución mínima recomendada de 1280 × 720. |
| Espacio disponible | Al menos 200 MB libres para registros y archivos temporales, además del espacio de la aplicación. |
| SQLite | Un archivo de base de datos local y permiso para leerlo o modificarlo. No requiere servidor. |
| MySQL o PostgreSQL | Un servidor en ejecución, una cuenta con los permisos necesarios y acceso de red al servidor. |

La instalación detallada y la comprobación de estos requisitos se explican en el [capítulo 1](01-instalacion-y-modo-portable/README.md).

## Tabla de contenidos

1. **[Instalación, primer inicio y modo portable](01-instalacion-y-modo-portable/README.md)**  
   Requisitos, apertura de la aplicación y configuración portable.
2. **[Interfaz principal y paneles](02-interfaz-principal-y-paneles/README.md)**  
   Recorrido por los menús, paneles, editor, resultados y barra de estado.
3. **[Gestión de conexiones SQLite](03-gestion-de-conexiones-sqlite/README.md)**  
   Creación, prueba, edición y eliminación de conexiones a archivos locales.
4. **[Gestión de conexiones MySQL y PostgreSQL](04-gestion-de-conexiones-mysql-postgresql/README.md)**  
   Configuración y comprobación del acceso a servidores de bases de datos.
5. **[Explorador de esquemas y tablas](05-explorador-de-esquemas-y-tablas/README.md)**  
   Navegación por esquemas, tablas, columnas y otras propiedades de los datos.
6. **[Editor SQL y consultas SELECT](06-editor-sql-y-consultas-select/README.md)**  
   Escritura y ejecución de consultas para recuperar información.
7. **[Operaciones DML y confirmación segura](07-operaciones-dml-y-confirmacion-segura/README.md)**  
   Inserción, actualización y eliminación de registros con confirmaciones de seguridad.
8. **[Visor de resultados y estadísticas](08-visor-de-resultados-y-estadisticas/README.md)**  
   Lectura de resultados y consulta de estadísticas básicas.
9. **[Historial de consultas y favoritos](09-historial-y-favoritos/README.md)**  
   Recuperación de consultas anteriores y guardado de consultas frecuentes.
10. **[Generadores SQL y CREATE TABLE](10-generadores-sql-y-create-table/README.md)**  
    Ayuda para construir sentencias y definir nuevas tablas.
11. **[Exportación a CSV, JSON y Excel](11-exportacion-csv-json-excel/README.md)**  
    Guardado de resultados en archivos para utilizarlos en otras herramientas.
12. **[Importación desde CSV y JSON](12-importacion-csv-json/README.md)**  
    Incorporación de datos externos a una base de datos.
13. **[Atajos de teclado, temas y personalización](13-atajos-temas-y-personalizacion/README.md)**  
    Accesos rápidos, apariencia y respaldo de la configuración personal.
14. **[Solución de problemas y preguntas frecuentes](14-solucion-de-problemas-y-faq/README.md)**  
    Diagnóstico de errores habituales y respuestas a dudas frecuentes.

## ¿Necesitas ayuda?

Si la aplicación no se abre, no puedes conectarte o una consulta no produce el resultado esperado, revisa [Solución de problemas y preguntas frecuentes](14-solucion-de-problemas-y-faq/README.md). Antes de intentar una solución que modifique datos, realiza un respaldo de la base de datos.
