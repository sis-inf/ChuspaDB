# Registro de Cambios (Changelog)

Todos los cambios notables en este proyecto serán documentados en este archivo.

El formato se basa en [Keep a Changelog](https://keepachangelog.com/es-ES/1.0.0/),
y este proyecto adhiere a [SemVer](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Añadido
- Persistencia del historial de consultas en `historial.json` dentro del directorio de ChuspaDB, con recarga entre sesiones, límite de 50 entradas y guardado seguro.
- Panel de estadísticas de la sesión integrado en la ventana principal, con registro de resultados y errores y opción para limpiar los contadores; la ventana carga la hoja de estilos existente para poder iniciar.
- Documentación detallada de Casos de Uso del sistema.
- Diccionario de datos con la estructura de las tablas `libros`, `socios` y `prestamos`.
- Guía de instalación y configuración para entorno local.
- Módulo de persistencia y soporte para base de datos PostgreSQL.
- Componente `ExportadorJSON` para la extracción estructurada de datos.
- Componente `ExportadorExcel` para la exportación de resultados de consultas a archivos Excel (.xlsx) usando Apache POI.
- Panel de administración e historial de consultas mediante `HistorialQuerys`.
- Motor de validación semántica mediante `SqlValidator`.
- Herramienta de generación dinámica de sentencias mediante `GeneradorSQL`.

### Corregido
- El explorador muestra las tablas de las conexiones SQLite, MySQL y PostgreSQL, utilizando los metadatos correspondientes a cada motor y actualizando el árbol en el hilo de JavaFX (#1788).
- Placeholder del editor SQL compatible con `CodeArea` y control SSL presente en el diálogo de conexiones.
- CI usa JDK 25, requerido por JavaFX 27, en su compilación y pruebas.
- Pruebas alineadas con la identidad documentada de favoritos, las etiquetas visibles de motores y la precisión decimal del JSON.
- Compilación modular de RichTextFX, acceso a errores del historial y uso de los accesores de `EntradaHistorial`; CI con JDK 25 y pruebas JavaFX en pantalla virtual.
- Pruebas antiguas que esperaban aceptar datos inválidos o exportaciones Excel con filas de longitud inconsistente.
- Flujo de integración de Pull Requests apuntando correctamente a la rama `dev`.
- Limpieza y reestructuración de archivos sueltos y temporales en la raíz del proyecto.
- `EjecutorQuery.ejecutar()` ahora lanza `ErrorQuery` en vez de devolver `ResultadoQuery.deError(...)`, unificando el manejo de errores SQL con `ConnectionProvider` y conservando el mensaje original del error.
- `getTablas()` en los 3 DAO de conexión (MySQL, PostgreSQL, SQLite) ahora reutiliza los datos reales de la última conexión abierta, en vez de valores codificados como `localhost`.
- Diálogo «Acerca de» conectado al menú, mostrando el nombre del proyecto, la versión `0.1.0` y la licencia MIT.

### Cambiado
- Refactorizaciones estructurales y optimizaciones de rendimiento aplicadas a lo largo del sprint actual.

## [0.1.0] - 2026-04-19

### Añadido
- Estructura inicial del proyecto ChuspaDB.
- Configuración básica del repositorio y rama de desarrollo.
- Creación de la carpeta de documentación (`docs/`).
- **Conectividad multi-motor**
  - Soporte para MySQL, PostgreSQL y SQLite mediante `ConexionDAOMySQL`, `ConexionDAOPostgreSQL` y `ConexionDAOSQLite`.
  - Gestión de conexiones con `ConnectionProvider` y almacenamiento de las conexiones guardadas en `conexiones.json` mediante `RepositorioConexionesJSON`.
  - Diálogo para crear nuevas conexiones.
- **Editor SQL**
  - Editor con resaltado de sintaxis.
  - Ejecución asíncrona de consultas mediante `EjecutorQueryAsync`.
  - Validación de operaciones DML.
  - Generación de sentencias SQL mediante `GeneradorSQL`.
  - Favoritos de consultas mediante `GestorFavoritos`.
- **Explorador de esquemas**
  - Exploración de esquemas y tablas mediante `ExploradorEsquemas`, mostrada en el árbol de conexiones y en el panel de información de tabla.
- **Exportación**
  - Exportación de resultados a CSV mediante `ExportadorCSV`.
  - Exportación de resultados a JSON mediante `ExportadorJSON`.
  - Exportación de resultados a Excel (.xlsx) mediante `ExportadorExcel`.
- **Historial**
  - Registro del historial de consultas mediante `HistorialQuerys` y panel de historial.
