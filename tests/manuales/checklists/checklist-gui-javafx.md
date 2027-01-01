# Checklist ejecutable de interfaz gráfica JavaFX

## Objetivo y alcance
- *Funcionalidades cubiertas:* Flujo visual de la aplicación JavaFX de ChuspaDB, apertura y cierre de diálogos modales, paneles redimensionables, barra de estado, atajos de teclado, legibilidad de mensajes de error y operación sin conexión activa.
- *Rutas y pantallas de referencia:* src/main/resources/fxml/*.fxml y src/main/java/edu/sisinf/estante/controller/VentanaPrincipalController.java (base dev).
- *Fuera de alcance:* Pruebas automatizadas unitarias/de integración de repositorios SQL, migraciones de esquema y escenarios específicos de servidores remotos MySQL/PostgreSQL salvo donde se indique explícitamente.

## Entorno y precondiciones
- *JDK:* 17+
- *Maven:* 3.8+
- *Arranque:* mvn javafx:run sobre dev usando archivo SQLite local (sin requerir servidor externo salvo en casos específicos de MySQL/PostgreSQL).
- *Precondiciones:* Base de datos local limpia o respaldada antes de iniciar; ventana maximizada o en resolución estándar de escritorio.

## Referencia y regla de independencia
- *Archivo de planificación:* tests/manuales/checklists/checklist-gui-javafx.md
- *Regla de independencia:* Este checklist solo puede ejecutarse una vez que este archivo esté fusionado en dev, y la ejecución debe realizarla una persona distinta al autor de la planificación.

## Casos de prueba

| ID | Tipo | Escenario | Datos de entrada concretos | Pasos de ejecución | Resultado esperado verificable |
| :--- | :--- | :--- | :--- | :--- | :--- |
| DB-CHK-GUI-01 | Válido | Arranque de ventana principal y barra de estado | SQLite local test_gui.db | 1. Ejecutar mvn javafx:run. 2. Observar ventana principal y barra inferior. | La ventana carga sin excepciones y la barra de estado es visible. |
| DB-CHK-GUI-02 | Válido | Apertura y cierre de diálogo modal de nueva conexión | Nombre: LocalSQLite, ruta: test_gui.db | 1. Abrir diálogo de nueva conexión. 2. Cancelar o cerrar con Esc/botón cerrar. | El modal abre y cierra limpiamente sin bloquear la ventana principal. |
| DB-CHK-GUI-03 | Borde | Redimensionamiento de paneles laterales y centrales | Ventana de 1280x720 a 800x600 | 1. Arrastrar divisores de paneles. 2. Redimensionar la ventana. | Los paneles se redimensionan sin recortes severos ni solapamientos. |
| DB-CHK-GUI-04 | Válido | Navegación entre vistas FXML principales | Vistas registradas en src/main/resources/fxml/*.fxml | 1. Alternar entre las vistas disponibles desde el menú/controles. | Cada vista renderiza su FXML sin errores en consola. |
| DB-CHK-GUI-05 | Válido | Atajos de teclado básicos en ventana activa | Foco en ventana principal | 1. Probar navegación por Tab y cierre modal con Esc. | El foco avanza de forma predecible y los atajos responden. |
| DB-CHK-GUI-06 | Inválido | Conexión con ruta de archivo inexistente | Ruta: /tmp/no_existe_chuspadb.db | 1. Intentar abrir/conectar con la ruta indicada. | Se muestra un mensaje de error legible y accionable. |
| DB-CHK-GUI-07 | Borde | Nombre de conexión vacío o solo espacios | Nombre: "   " | 1. Ingresar el valor en el formulario de conexión. 2. Intentar guardar/conectar. | Se rechaza o advierte con mensaje claro sin cerrar abruptamente la app. |
| DB-CHK-GUI-08 | Inválido | Consulta SQL vacía o con sintaxis inválida | Query: SELECT FROM | 1. Abrir editor/panel de consulta. 2. Ejecutar el texto indicado. | Se informa el error de forma legible y la barra de estado permanece visible. |
| DB-CHK-GUI-09 | Válido | Operación sin conexión de red activa | Red/Wi-Fi deshabilitada, SQLite local | 1. Desactivar conexión de red. 2. Abrir y consultar base local. | La app funciona en modo local sin cuelgues ni errores de red inesperados. |
| DB-CHK-GUI-10 | Borde | Apertura y cierre secuencial de diálogos modales | 3 ciclos abrir/cerrar modal | 1. Abrir modal, cerrar, repetir 3 veces. | No quedan instancias huérfanas ni pérdida de foco en la ventana principal. |

## Plantilla de registro de resultados

| ID | Resultado real | Estado (Pasa/Falla/Bloqueado) | Evidencia | Bug (#) |
| :--- | :--- | :--- | :--- | :--- |
| DB-CHK-GUI-01 | | | | |
| DB-CHK-GUI-02 | | | | |
| DB-CHK-GUI-03 | | | | |
| DB-CHK-GUI-04 | | | | |
| DB-CHK-GUI-05 | | | | |
| DB-CHK-GUI-06 | | | | |
| DB-CHK-GUI-07 | | | | |
| DB-CHK-GUI-08 | | | | |
| DB-CHK-GUI-09 | | | | |
| DB-CHK-GUI-10 | | | | |
