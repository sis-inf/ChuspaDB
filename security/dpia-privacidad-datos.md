# Evaluación de impacto en la protección de datos (DPIA) — ChuspaDB

| Información | Valor |
|---|---|
| Documento | Evaluación de impacto en la protección de datos (DPIA) |
| Versión | 1.0 |
| Fecha | 2026-12-10 |
| Issue | [#1640](https://github.com/sis-inf/ChuspaDB/issues/1640) |
| Rama | `security/dpia-privacidad-db` (creada desde `dev`) |
| Alcance | Aplicación cliente de escritorio ChuspaDB y sus flujos de datos locales |
| Estado | Borrador para revisión y aprobación |
| Documentos relacionados | `security/modelo-amenazas.md` (#1590), `security/revisiones/credenciales-y-conexiones.md` (#1591), `security/revisiones/validacion-dml-y-generadores.md` (#1592), `security/revisiones/importadores-y-excel.md` (#1593), `docs/diccionario-datos.md` |

> Este documento es una evaluación de privacidad, no un análisis de vulnerabilidades. El modelo de amenazas STRIDE de #1590 cubre la seguridad de la aplicación; esta DPIA se centra en el impacto sobre las personas cuando ChuspaDB trata datos personales en equipos locales, y reutiliza sus hallazgos como evidencia técnica.

## 1. Resumen ejecutivo

ChuspaDB es un cliente de bases de datos de escritorio (Java/JavaFX) que guarda perfiles de conexión, ejecuta SQL, muestra resultados, mantiene un historial de consultas en memoria y exporta tablas completas a CSV, JSON y Excel. No tiene telemetría, sincronización en la nube ni servidor propio: **todo el tratamiento ocurre en el equipo de la persona usuaria**. Por eso, los riesgos de privacidad no dependen solo de la aplicación, sino de dónde vive ese equipo, quién lo comparte y qué se hace con los archivos que produce.

Los hallazgos principales son:

1. **Exportaciones sin cifrar y sin control de retención.** Los archivos CSV, JSON y Excel se escriben directamente en la ruta que elige la persona usuaria, sin cifrado, sin contraseña, sin clasificación y sin borrado posterior. En un laboratorio con carpetas compartidas, unidades de red o USB, una exportación con datos personales puede quedar accesible para terceros.
2. **Credenciales en texto plano.** `conexiones.json` guarda la contraseña JDBC sin cifrar y con permisos por defecto (`rw-r--r--` en Linux, medido en #1591). En un equipo compartido o en modo portable, quien lea el archivo obtiene acceso a la base de datos y, con ello, a los datos personales que contiene.
3. **Historial de consultas en memoria y visible en la sesión.** El historial conserva las últimas 50 sentencias SQL, que pueden incluir filtros con nombres, documentos, correos o calificaciones. Hoy no se persiste y se pierde al cerrar la aplicación, pero en un equipo compartido el siguiente usuario puede ver el historial si la sesión queda abierta. Si en el futuro se persiste, el riesgo aumenta.
4. **Logs con metadatos y texto de error.** Logback escribe en `~/.ChuspaDB/logs` durante 14 días (hasta 100 MB) y `ConnectionProvider` usa `java.util.logging` fuera de ese patrón. Se registran URL JDBC, host, base de datos, rutas de exportación y mensajes de error del driver; el SQL completo solo aparece en niveles de depuración, pero la configuración y los mensajes no están enmascarados.
5. **Riesgo específico de laboratorios universitarios.** El uso de cuentas locales compartidas, equipos de uso rotativo, carpetas redirigidas o sincronizadas, imágenes de disco restauradas y respaldos institucionales convierte archivos privados en elementos que sobreviven al usuario y circulan fuera de su control.

**Conclusión preliminar:** para uso con datos personales reales, el riesgo inherente es **alto** en exportaciones, credenciales, modo portable y sesiones compartidas. Con los controles técnicos y organizativos de prioridad 1 de la sección 9, el riesgo residual puede reducirse a **medio**, aceptable bajo las condiciones de la sección 11. Mientras esos controles no estén implantados, se recomienda usar ChuspaDB en laboratorios solo con **datos sintéticos o anonimizados**, o aplicar las medidas compensatorias organizativas indicadas.

## 2. Objeto, alcance y exclusiones

### 2.1 Objeto

Determinar si el tratamiento de datos personales que permite ChuspaDB puede generar un riesgo elevado para los derechos y libertades de las personas, evaluar su severidad y definir medidas de mitigación proporcionadas.

### 2.2 Alcance incluido

- Flujos locales de conexión, consulta, historial, favoritos, exportaciones y logs.
- Archivos persistidos en `<user.home>/.chuspadb/`, `<user.home>/.ChuspaDB/logs/` y rutas elegidas por la persona usuaria.
- Modo portable (`portable.flag` junto al JAR).
- Escenarios de laboratorios universitarios con equipos compartidos, cuentas compartidas, unidades de red, USB, respaldos y reimágenes.
- Riesgos derivados de la memoria del proceso, archivos temporales del sistema operativo y respaldos del equipo, en la medida en que la aplicación influye en ellos.

### 2.3 Exclusiones

- Seguridad del servidor de base de datos, de su motor, de su red y de sus copias de seguridad, que se rigen por los controles de la institución.
- Endurecimiento general del sistema operativo, salvo las medidas que la aplicación o el laboratorio deban exigir para proteger sus archivos.
- Datos tratados por terceros fuera de ChuspaDB (correo, unidades en la nube, plataformas académicas).
- Evaluación legal de la base de licitud, que corresponde a la institución responsable del tratamiento.

### 2.4 Archivos que este documento modifica

Ninguno. Este issue crea únicamente `security/dpia-privacidad-datos.md`. No se modifica código, configuración ni documentación existente.

## 3. Metodología y fuentes

La evaluación sigue la estructura habitual de una DPIA (identificación del tratamiento, necesidad y proporcionalidad, riesgos, medidas, riesgo residual y revisión), alineada con el artículo 35 del RGPD, las guías de la AEPD y la norma ISO/IEC 29134. Se adapta una matriz cualitativa de probabilidad e impacto para evitar falsa precisión.

Fuentes utilizadas:

| Fuente | Uso en esta DPIA |
|---|---|
| `security/modelo-amenazas.md` (#1590) | Activos, fronteras de confianza, amenazas y estado de controles |
| `security/revisiones/credenciales-y-conexiones.md` (#1591) | Evidencia medida sobre `conexiones.json`, permisos, memoria, `toString()` y logs |
| `security/revisiones/importadores-y-excel.md` (#1593) | Comportamiento de exportadores CSV/JSON/Excel, inyección de fórmulas y escritura directa |
| `docs/diccionario-datos.md` | Estructura de `conexiones.json`, `favoritos.json` e historial no persistente |
| Código de `dev` (commit `94d1d0f`) | Rutas, configuración de logs, historial, exportadores y flujo de la interfaz |

Los números de línea y las rutas pueden cambiar con nuevos commits. Las afirmaciones sobre permisos están medidas en Linux; Windows no se midió y se trata como limitación.

Escala de probabilidad:

| Valor | Probabilidad | Criterio |
|---|---|---|
| 1 | Baja | Requiere una combinación poco habitual de condiciones |
| 2 | Media | Puede ocurrir en el uso normal del laboratorio |
| 3 | Alta | Es esperable en el uso compartido descrito |
| 4 | Muy alta | Ocurre de forma sistemática si no hay control |

Escala de impacto:

| Valor | Impacto | Criterio |
|---|---|---|
| 1 | Bajo | Molestia menor, sin identificación de personas |
| 2 | Medio | Divulgación limitada de datos identificativos o académicos |
| 3 | Alto | Divulgación de datos personales sensibles o de un conjunto amplio de personas |
| 4 | Crítico | Acceso masivo a datos sensibles, credenciales o bases completas, con daño reputacional o legal grave |

Severidad inherente y residual: **Baja** (1–3), **Media** (4–7), **Alta** (8–11), **Crítica** (12–16), calculada como probabilidad × impacto.

## 4. Descripción del tratamiento

### 4.1 Naturaleza y finalidad

ChuspaDB permite a una persona conectarse a una base de datos MySQL, PostgreSQL o SQLite, explorar su esquema, ejecutar consultas, visualizar resultados y exportarlos. La finalidad legítima es académica, docente o administrativa: prácticas de bases de datos, consulta de información institucional y apoyo a tareas de laboratorio.

El tratamiento es **local y efímero por diseño en su mayor parte**, pero deja rastros persistentes:

- configuración y credenciales en `conexiones.json`;
- consultas favoritas en `favoritos.json`;
- historial de la sesión en memoria;
- logs de aplicación en `~/.ChuspaDB/logs/`;
- archivos exportados en la ruta que elija la persona usuaria.

No hay cuentas de usuario propias, autenticación central, sincronización, telemetría ni acceso remoto por parte de los mantenedores del proyecto.

### 4.2 Roles y responsabilidades

| Rol | Quién | Responsabilidad |
|---|---|---|
| Responsable del tratamiento | Universidad o institución que decide usar la base de datos y ChuspaDB | Determinar finalidades, base de licitud, retención y medidas organizativas |
| Operador | Estudiante, docente o personal que usa la aplicación | Elegir conexiones, ejecutar consultas, exportar y custodiar los archivos |
| Administrador de la base de datos | Área de TI o docente | Gestionar cuentas, privilegios, copias y accesos al servidor |
| Administrador del laboratorio | Personal de soporte | Mantener equipos, cuentas locales, imágenes, respaldos y políticas de uso |
| Mantenedores de ChuspaDB | Proyecto | No acceden a datos de usuarios; pueden mejorar controles y documentación |
| Delegado de Protección de Datos / oficina de privacidad | Institución | Aprobar la DPIA, atender derechos y gestionar incidentes |

ChuspaDB no actúa como encargado del tratamiento por sí mismo: es una herramienta local. Si la institución contrata soporte, alojamiento o backup con terceros, deberá formalizar el contrato de encargo correspondiente.

### 4.3 Categorías de datos y personas afectadas

| ID | Categoría | Ejemplos | Origen | Sensibilidad |
|---|---|---|---|---|
| D1 | Datos de conexión | Host, puerto, base de datos, motor, SSL, etiquetas | Diálogo de conexión | Metadatos; revelan topología interna |
| D2 | Credenciales | Usuario y contraseña JDBC | Diálogo de conexión | Alta; permiten acceso a D3 y D4 |
| D3 | Consultas y favoritos | SQL con literales, filtros, nombres de tablas y columnas | Editor SQL y favoritos | Variable; pueden contener identificadores y datos personales |
| D4 | Resultados y exportaciones | Filas completas de tablas, vistas o joins | Resultado de consultas | Variable; pueden incluir datos académicos, de contacto o sensibles |
| D5 | Historial de sesión | SQL, base de datos, fecha, duración, éxito | Ejecución de consultas | Variable; mismo contenido que D3 |
| D6 | Logs | URL JDBC, host, rutas, mensajes del driver, SQL en depuración | Aplicación, driver y sistema | Variable; metadatos y posibles fragmentos de D3/D4 |
| D7 | Configuración y preferencias | Rutas, favoritos, etiquetas | Uso de la aplicación | Baja por sí sola; contextualiza D1–D5 |

Personas afectadas: estudiantes y aspirantes (datos académicos, identificadores, contacto), docentes y personal (datos laborales y de contacto), egresados, terceros cuyos datos estén en la base institucional y, en general, cualquier persona cuyos datos aparezcan en una consulta o exportación. También puede haber **categorías especiales** (salud, discapacidad, origen, creencias) si la base las contiene, aunque ChuspaDB no las trate de forma específica.

### 4.4 Inventario de flujos de datos locales

| ID | Flujo | Origen → Destino | Datos | Formato y ubicación | Cifrado y acceso actual | Retención actual |
|---|---|---|---|---|---|---|
| F1 | Alta de conexión | Persona usuaria → diálogo → memoria | D1, D2 | Campos de la interfaz; `PasswordField` | En memoria; sin registro deliberado de la contraseña | Mientras dura el diálogo o la conexión |
| F2 | Persistencia de conexiones | Aplicación → disco local | D1, D2 | `conexiones.json` en `<user.home>/.chuspadb/` o junto al JAR en modo portable | **Sin cifrado**; permisos por defecto; contraseña en claro | Indefinida hasta borrado manual |
| F3 | Conexión JDBC | Aplicación → servidor de BD | D1, D2 y consultas | Protocolo JDBC; TLS según configuración | Depende de SSL/TLS configurado; no se fuerza por defecto | Durante la conexión |
| F4 | Ejecución y visualización | Servidor → memoria → tabla de la interfaz | D3, D4 | Memoria del proceso y controles JavaFX | Memoria no cifrada; visible en pantalla | Hasta cerrar la aplicación o cambiar de resultado |
| F5 | Historial de sesión | Aplicación → memoria | D5 | `HistorialQuerys`, últimas 50 entradas | Memoria no cifrada; sin persistencia | Hasta cerrar la aplicación o limpiar el historial |
| F6 | Consultas favoritas | Aplicación → disco local | D3 | `favoritos.json` en `<user.home>/.chuspadb/` | **Sin cifrado**; permisos no endurecidos (heredados del directorio) | Indefinida hasta borrado manual |
| F7 | Exportación CSV/JSON/Excel | Aplicación → disco o medio elegido | D4 | Archivo elegido con `FileChooser`; escritura directa | **Sin cifrado ni contraseña**; permisos según el sistema | Indefinida; fuera del control de la aplicación |
| F8 | Logs de aplicación | Aplicación → disco local | D6 | `~/.ChuspaDB/logs/chuspadb.log` y rotaciones | **Sin cifrado**; permisos según `umask`, no se endurecen | 14 días o 100 MB, según `logback.xml` |
| F9 | Logs JUL del proveedor de conexión | Aplicación → stderr | D6 | Consola o captura de stderr; sin rotación propia | Sin cifrado ni patrón | Según la consola o el sistema |
| F10 | Copias, swap y volcados | SO → disco, backup o soporte | D1–D6 | Imágenes, páginas de intercambio, crash dumps, respaldos | Depende del SO y de la institución | Según políticas de TI |
| F11 | Modo portable | Aplicación → carpeta del JAR o medio extraíble | D1, D2, D3, D5 | `.chuspadb/` junto al ejecutable | **Sin cifrado**; puede estar en una carpeta compartida o USB | Indefinida; viaja con el medio |
| F12 | Borrado y fin de uso | Persona usuaria → sistema de archivos | D1–D6 | Borrado lógico o físico | No hay borrado seguro integrado | Depende del usuario y del SO |

```mermaid
flowchart LR
    U[Persona usuaria] -->|D1, D2| APP[ChuspaDB]
    APP -->|F2: conexiones.json| HOME[(~/.chuspadb)]
    APP <-->|F3: JDBC/TLS| DB[(Base de datos)]
    DB -->|D3, D4| APP
    APP -->|F5: historial en memoria| MEM[(Memoria del proceso)]
    APP -->|F6: favoritos.json| HOME
    APP -->|F7: CSV / JSON / XLSX| EXP[(Ruta elegida: disco, red, USB)]
    APP -->|F8, F9: logs| LOG[(~/.ChuspaDB/logs, stderr)]
    HOME -.->|F10: copias, imágenes, respaldos| BKP[(Backups institucionales)]
    EXP -.->|F10| BKP
    LOG -.->|F10| BKP
    APP -.->|F11: modo portable| USB[(Carpeta compartida / USB)]
```

### 4.5 Retención y ciclo de vida

| Dato | Dónde | Retención actual | Borrado |
|---|---|---|---|
| Conexiones y credenciales | `conexiones.json` | Indefinida | Manual, eliminando el archivo o la conexión |
| Favoritos | `favoritos.json` | Indefinida | Manual |
| Historial | Memoria | Hasta cerrar la aplicación o pulsar “Limpiar” | Automático al cerrar; manual desde el panel |
| Resultados en pantalla | Memoria | Hasta cambiar de resultado o cerrar | Automático al cerrar; sin borrado seguro de memoria |
| Exportaciones | Ruta elegida | Indefinida | Manual; sin borrado seguro integrado |
| Logs | `~/.ChuspaDB/logs` | 14 días / 100 MB | Rotación automática de Logback; no borra copias externas |
| Logs JUL | Consola / stderr | Según el terminal o la captura | Fuera del control de la aplicación |

## 5. Necesidad y proporcionalidad

### 5.1 Minimización

ChuspaDB necesita la conexión, el SQL y los resultados para cumplir su finalidad. Sin embargo:

- El historial guarda la **sentencia SQL completa**, no una versión redactada; puede contener identificadores, filtros y literales con datos personales.
- Las exportaciones copian **filas completas**, aunque la persona solo necesite una parte; no hay selección de columnas ni advertencia de minimización.
- Los logs conservan URL, host, base de datos y rutas de exportación más tiempo del necesario para diagnosticar.
- `conexiones.json` y `favoritos.json` no tienen caducidad ni limpieza automática.

La finalidad es legítima, pero el tratamiento **no es mínimamente invasivo por defecto**: la configuración favorece la comodidad (recordar credenciales, conservar historial, exportar rápido) sobre la privacidad.

### 5.2 Limitación de finalidad

Los datos se usan para la finalidad declarada (consulta y exportación). El riesgo no viene de un uso secundario por parte de ChuspaDB, sino de la **reutilización de los archivos** por otras personas, herramientas o servicios (correo, nube, USB, impresión) sin control.

### 5.3 Transparencia

No hay aviso de privacidad dentro de la aplicación, ni advertencia al exportar datos personales, ni indicación de que `conexiones.json` contiene la contraseña en claro. La persona usuaria no recibe información sobre dónde quedan los archivos ni durante cuánto tiempo.

### 5.4 Derechos de las personas

Al ser archivos locales, el acceso, la rectificación y la supresión dependen de que la persona usuaria o el personal de TI localicen y borren los archivos. No existe una función de “borrar todos mis datos” ni un inventario automático de exportaciones. Esto dificulta atender derechos y aumenta el riesgo de retención indefinida.

## 6. Riesgos de privacidad

### 6.1 Catálogo y evaluación

| ID | Riesgo | Datos afectados | Prob. | Impacto | Severidad inherente | Controles existentes | Prob. residual | Impacto residual | Severidad residual |
|---|---|---|---|---|---|---|---|---|---|
| R1 | Exportación con datos personales queda sin cifrar en disco, USB o carpeta compartida | D4 | 4 | 3 | **Crítica (12)** | El usuario elige la ruta; no hay cifrado ni advertencia | 2 | 3 | Media (6) |
| R2 | Archivo exportado se sincroniza a nube o se envía por correo sin control | D4 | 3 | 3 | **Alta (9)** | Ninguno | 2 | 3 | Media (6) |
| R3 | Historial visible para el siguiente usuario de un equipo compartido | D3, D5 | 3 | 2 | **Alta (8)** | Se pierde al cerrar; botón “Limpiar” | 2 | 2 | Media (4) |
| R4 | Historial persistido en el futuro sin cifrado ni retención | D3, D5 | 2 | 3 | **Alta (8)** | Hoy no se persiste | 1 | 3 | Baja (3) |
| R5 | Logs con URL, host, base de datos, rutas o mensajes del driver accesibles en el equipo | D6 | 3 | 2 | **Alta (8)** | Rotación 14 días; consola solo WARN | 2 | 2 | Media (4) |
| R6 | Logs con SQL o valores personales en niveles de depuración o mensajes de error | D3, D4, D6 | 2 | 3 | **Alta (8)** | Nivel INFO por defecto; FINE apagado | 2 | 2 | Media (4) |
| R7 | Credenciales en texto plano permiten acceso a toda la base | D1, D2, D4 | 3 | 4 | **Crítica (12)** | `toString()` sin contraseña; URL sin credenciales | 2 | 3 | Media (6) |
| R8 | Modo portable deja credenciales y datos junto al JAR, en carpeta compartida o USB | D1, D2, D3, D5 | 3 | 3 | **Alta (9)** | Aviso no verificado; mismo formato que el modo normal | 2 | 3 | Media (6) |
| R9 | Favoritos conservan SQL con datos personales de forma indefinida | D3 | 3 | 2 | **Alta (8)** | Borrado manual | 2 | 2 | Media (4) |
| R10 | Sesión abierta sin bloqueo muestra resultados, historial o conexiones | D2, D3, D4 | 3 | 2 | **Alta (8)** | Bloqueo del SO, no de la aplicación | 2 | 2 | Media (4) |
| R11 | Respaldos, imágenes de disco o reimágenes conservan archivos que se creían borrados | D1–D6 | 3 | 3 | **Alta (9)** | Política de TI, no de la aplicación | 2 | 3 | Media (6) |
| R12 | CSV con fórmulas exfiltra datos al abrirse en una hoja de cálculo | D4 | 2 | 3 | **Alta (8)** | Ninguno en `ExportadorCSV` | 1 | 3 | Baja (3) |
| R13 | Errores y mensajes muestran datos en pantalla ante terceros | D3, D4, D6 | 3 | 1 | **Media (3)** | Algunos textos fijos en el diálogo de prueba | 2 | 1 | Baja (2) |
| R14 | No hay trazabilidad de quién exportó qué, lo que impide detectar y contener incidentes | D4, D6 | 3 | 2 | **Alta (8)** | Solo se registra la ruta de la exportación en logs | 2 | 2 | Media (4) |
| R15 | Borrado incompleto de archivos en SSD, copias o papeleras digitales | D1–D6 | 2 | 3 | **Alta (8)** | Ninguno | 2 | 3 | Media (6) |

> La severidad residual supone que se aplican los controles de prioridad 1 de la sección 9. Sin ellos, debe usarse la severidad inherente.

### 6.2 Escenario A: archivos exportados sin cifrar

**Cómo ocurre.** La persona ejecuta una consulta que devuelve datos personales y pulsa exportar. `ExportadorCSV`, `ExportadorJSON` o `ExportadorExcel` abren directamente el archivo destino y escriben las filas. `PanelResultadoQueryController` registra la ruta en el log y no pide confirmación adicional ni clasifica el contenido. El archivo queda en la ruta elegida, con los permisos que otorgue el sistema operativo.

**Por qué importa.** Una exportación es una **copia íntegra** de los datos, fuera de los controles de la base de datos. Puede acabar en el escritorio, en una carpeta compartida, en una unidad de red, en un USB o adjunta a un correo. No hay cifrado, contraseña, marca de agua, fecha de caducidad ni borrado automático.

**Agravantes específicos del laboratorio.** Carpetas de “Descargas” o “Escritorio” redirigidas a un servidor, sincronización automática con la nube, equipos usados por varias personas, falta de bloqueo de sesión y respaldos que copian todo el perfil. Un archivo llamado `alumnos.csv` puede contener nombres, documentos y notas, y ser accesible para cualquier compañero.

**Controles actuales.** Solo la elección manual de la ruta. No hay advertencia, cifrado, clasificación, retención ni borrado seguro. La revisión #1593 añade que `ExportadorCSV` no neutraliza fórmulas, lo que puede provocar exfiltración al abrirlo en Excel.

**Riesgo.** Inherente **crítico**; residual **alto** si no se implementa cifrado o una ubicación controlada.

### 6.3 Escenario B: historial compartido en PCs de laboratorio

**Cómo ocurre.** `HistorialQuerys` mantiene en memoria las últimas 50 consultas con su SQL completo, base de datos, fecha, duración y resultado. `EntradaHistorial` no redacta literales ni limita el contenido a metadatos. El panel de historial está previsto para mostrar esas entradas y permitir reutilizarlas.

**Estado actual.** En el commit auditado, `HistorialQuerys` no tiene llamadores en `src/main/java` y el panel no se carga desde el código; el historial es, por diseño documentado, **no persistente** y se pierde al cerrar la aplicación (`docs/diccionario-datos.md`). Por tanto, el riesgo de persistencia es hoy bajo, pero el riesgo de **exposición durante la sesión** sigue siendo real cuando el equipo se comparte.

**Por qué importa.** El SQL puede contener datos personales en filtros y literales: `WHERE dni = '...'`, `WHERE nombre LIKE '%...%'`, `WHERE correo = '...'`, o columnas de notas. En un equipo compartido, si la persona no cierra la aplicación ni bloquea la sesión, el siguiente usuario puede ver el historial en pantalla o reutilizar una consulta con datos reales. Si en el futuro se persiste en disco, el riesgo se convierte en el de un archivo más, sin cifrado ni retención.

**Agravantes específicos del laboratorio.** Cuenta local compartida (`lab`, `alumno`, `invitado`), equipos que no se apagan entre clases, sesiones remotas, grabación de pantalla, soporte técnico con acceso al perfil y prácticas con datos reales en lugar de datos sintéticos.

**Controles actuales.** Límite de 50 entradas, borrado manual y pérdida al cerrar. No hay redacción, bloqueo automático, ni advertencia de que el historial puede contener datos personales.

**Riesgo.** Inherente **alto**; residual **medio** con cierre de sesión, borrado automático y datos sintéticos.

### 6.4 Escenario C: logs JDBC y de aplicación

**Cómo ocurre.** La aplicación usa SLF4J/Logback con archivo en `~/.ChuspaDB/logs/chuspadb.log`, rotación por tamaño (10 MB) y por día, retención de 14 días y tope de 100 MB. La raíz está en INFO y `edu.sisinf.chuspadb` en INFO. `ConnectionProvider` usa `java.util.logging` directamente, fuera de Logback, y escribe en stderr.

**Qué se registra.** Según #1591: URL JDBC completa en un `SEVERE` de `ConnectionProvider`, `e.getMessage()` del driver en `WARNING`, host, base de datos, SQLState, rutas de exportación y excepciones completas. El SQL completo aparece en `FINE` (apagado por defecto) y en algunos mensajes de depuración. No hay enmascarado en el patrón de Logback.

**Por qué importa.** Los logs no suelen considerarse “datos”, pero contienen metadatos de topología (host, base, usuario), rutas con nombres de archivos exportados y, en caso de error, texto del driver que puede incluir valores rechazados o detalles del esquema. En un equipo compartido, un log legible revela qué bases se usan, qué tablas se consultan y qué archivos se exportaron. La retención de 14 días amplía la ventana de exposición.

**Agravantes específicos del laboratorio.** Directorios de logs dentro del perfil compartido, respaldos del perfil, acceso de administradores y soporte, y capturas de stderr en terminales o herramientas de monitoreo.

**Controles actuales.** Rotación y límite de tamaño; nivel INFO por defecto; `Conexion.toString()` no incluye contraseña y las URL se construyen sin credenciales. No hay puente JUL→SLF4J, ni enmascarado, ni separación de logs por usuario.

**Riesgo.** Inherente **alto**; residual **medio** con enmascarado, unificación de logging, exclusión de URL completa y revisión de niveles.

### 6.5 Escenario D: conexiones y credenciales

**Cómo ocurre.** `RepositorioConexionesJSON` serializa los objetos `Conexion` con Jackson. La contraseña se guarda en claro en `conexiones.json`; el archivo y el directorio se crean con permisos por defecto (`rw-r--r--` y `rwxr-xr-x` en Linux, medidos en #1591). En modo portable, el archivo queda junto al JAR, posiblemente en una carpeta compartida o en un USB.

**Por qué importa.** Las credenciales no son datos personales en sí mismas, pero son la llave de acceso a datos personales. Una contraseña en claro convierte cualquier lectura del archivo en acceso potencial a toda la base. Si la cuenta es compartida o tiene privilegios excesivos, el impacto se multiplica.

**Agravantes específicos del laboratorio.** Cuenta de base de datos única para todo el grupo, credenciales de docente guardadas en el equipo del aula, modo portable en un USB que se presta, y falta de rotación de contraseñas.

**Controles actuales.** `toString()` omite la contraseña; la URL JDBC no incluye credenciales; el campo de contraseña usa `PasswordField`. No hay cifrado, permisos restrictivos, llavero del sistema ni rotación.

**Riesgo.** Inherente **crítico**; residual **alto** mientras no se cifre y restrinjan permisos.

### 6.6 Escenario E: modo portable y medios extraíbles

**Cómo ocurre.** Si existe `portable.flag` junto al JAR, `ConfiguracionApp` resuelve `.chuspadb/` en el directorio del ejecutable en lugar del home. La aplicación puede ejecutarse desde un USB, una carpeta de red o una ubicación compartida.

**Por qué importa.** El modo portable está pensado para comodidad, pero elimina la separación por perfil del sistema operativo. Las credenciales, favoritos e historial de configuración viajan con el medio. Si el USB se pierde o se presta, o si la carpeta es de lectura para otros, la exposición es directa.

**Controles actuales.** Ninguno específico; el modelo de amenazas advierte que el archivo queda fuera del home y posiblemente en una carpeta compartida.

**Riesgo.** Inherente **alto**; residual **medio** con aviso, exigencia de volumen cifrado y prohibición de credenciales reales en modo portable.

### 6.7 Escenario F: favoritos y otras persistencia de SQL

**Cómo ocurre.** `GestorFavoritos` guarda `favoritos.json` en `<user.home>/.chuspadb/` con nombre, SQL, motor y fecha. No hay cifrado ni retención. Un favorito puede contener una consulta con literales personales.

**Por qué importa.** A diferencia del historial, los favoritos **sí se persisten** y sobreviven al cierre. Pueden acumular consultas antiguas con datos reales y ser leídos por quien acceda al perfil.

**Controles actuales.** Borrado manual; sin cifrado ni redacción.

**Riesgo.** Inherente **alto**; residual **medio** con redacción, revisión y borrado periódico.

## 7. Evaluación de severidad

### 7.1 Riesgos que superan el umbral

Se consideran riesgos elevados para los derechos y libertades, y por tanto requieren medidas específicas y seguimiento, los siguientes:

| Riesgo | Motivo | Nivel inherente |
|---|---|---|
| R1, R2 | Copia íntegra de datos personales fuera del control de la base | Crítica / Alta |
| R7 | Credenciales en claro que abren toda la base | Crítica |
| R8, R11 | El dato sobrevive al usuario en USB, imagen, respaldo o carpeta compartida | Alta |
| R3, R4, R5, R6, R9 | Historial, favoritos y logs exponen SQL, rutas o metadatos | Alta |
| R10, R14, R15 | Sesión compartida, falta de trazabilidad y borrado incompleto | Alta |

### 7.2 Justificación del impacto

- **Datos académicos y de contacto** permiten identificar a estudiantes y afectar su privacidad, reputación o seguridad.
- **Datos sensibles** (salud, discapacidad, origen) elevan el impacto a crítico si la base los contiene.
- **Credenciales** no son datos personales, pero su filtración puede exponer todos los datos anteriores y permitir modificaciones.
- **Metadatos de topología** (host, base, tablas) facilitan ataques dirigidos y revelan la estructura interna de la institución.
- **Retención indefinida** de exportaciones y favoritos amplía la ventana de exposición y dificulta el cumplimiento del principio de limitación del plazo.

### 7.3 Evaluación global

Sin controles, el tratamiento presenta **riesgo alto** y, en los escenarios de exportaciones y credenciales, **crítico**. No se trata de un riesgo desproporcionado para la finalidad docente si se aplican medidas de minimización, cifrado, separación de sesiones y formación. La DPIA concluye que el tratamiento **puede realizarse** con las condiciones de la sección 11, pero no debe usarse con datos personales reales en equipos compartidos sin los controles P1.

## 8. Escenarios específicos de laboratorios universitarios

| Escenario | Cómo se materializa el riesgo | Riesgos | Medidas específicas |
|---|---|---|---|
| Cuenta local compartida (`lab`, `alumno`, `invitado`) | Todos comparten `conexiones.json`, `favoritos.json`, logs y carpeta de descargas; el historial de una persona queda en la sesión de la siguiente | R3, R5, R7, R10 | Prohibir cuentas compartidas; usar cuentas nominales; si no es posible, perfil temporal borrado al cerrar sesión y limpieza automática |
| Equipo compartido con cuentas nominales | El disco y los respaldos conservan datos de varias personas; un administrador o un compañero con permisos puede leer el perfil | R1, R7, R11 | Cifrado de disco, permisos 700/600, separación de perfiles y borrado del perfil al finalizar el curso |
| Sesión que queda abierta | El siguiente usuario ve resultados, historial o conexiones; puede exportar o modificar datos | R3, R10 | Bloqueo automático del SO, cierre de ChuspaDB al terminar, política de “pantalla limpia” |
| Carpeta de escritorio o descargas redirigida | La exportación se sincroniza con un servidor o con la nube y sale del equipo | R1, R2 | Exportar a una carpeta local cifrada; excluir la carpeta de la sincronización; borrar después de usar |
| Unidad de red o carpeta compartida del aula | Cualquier miembro del grupo puede leer el CSV/XLSX; a veces queda visible para todo el departamento | R1, R2 | Prohibir exportar datos reales a carpetas compartidas; usar grupos cerrados y permisos mínimos |
| USB o disco externo | El archivo viaja sin cifrado y se pierde o se presta | R1, R8 | Exigir USB cifrado; prohibir datos reales en medios extraíbles; borrar al finalizar |
| Modo portable en el aula | Credenciales y favoritos quedan junto al JAR en una carpeta compartida o en el USB | R7, R8 | Deshabilitar modo portable para datos reales; si se usa, volumen cifrado y sin credenciales de producción |
| Imagen de disco restaurada | La imagen puede incluir `conexiones.json`, logs y exportaciones de cursos anteriores; se clona en todos los equipos | R7, R11 | Crear imágenes sin perfiles de usuario; limpiar antes de capturar; rotar credenciales después de cada periodo |
| Respaldos institucionales | Los respaldos copian perfiles completos y se conservan más allá del borrado local | R11, R15 | Definir retención y exclusión de datos sensibles; cifrar respaldos; procedimiento de borrado verificable |
| Cuenta de base de datos compartida | No se puede atribuir una consulta o exportación a una persona; el impacto de una credencial filtrada es de todo el grupo | R7, R14 | Cuentas nominales por estudiante; privilegios mínimos; rotación al finalizar el curso |
| Personal de soporte con acceso administrativo | Puede leer perfiles, logs y exportaciones sin que quede traza | R5, R11, R14 | Acuerdos de confidencialidad, acceso justificado, registro de accesos y mínimo privilegio |
| Impresión o envío por correo | El archivo sale del entorno controlado y queda en papelera, servidor de correo o nube | R1, R2 | Política de impresión segura; evitar correo para datos personales; usar canales institucionales aprobados |
| Soporte remoto o uso compartido de pantalla | Un tercero ve resultados o historial durante la sesión | R3, R10, R13 | Cerrar sesión antes de soporte; usar cuentas de soporte auditadas; no compartir pantalla con datos reales |
| Baja o reasignación del equipo | El disco se reutiliza sin borrado seguro y los archivos pueden recuperarse | R1, R11, R15 | Borrado seguro o destrucción del disco; reimagen certificada; inventario de bajas |

## 9. Medidas de mitigación

Prioridades:

- **P1 — Inmediata (0–30 días):** obligatoria antes de usar datos personales reales en equipos compartidos.
- **P2 — Corto plazo (30–90 días):** necesaria para consolidar el riesgo residual medio.
- **P3 — Medio plazo (90–180 días):** mejora continua y defensa en profundidad.

### 9.1 Controles técnicos

| ID | Medida | Riesgos | Prioridad | Responsable | Verificación | Estado actual |
|---|---|---|---|---|---|---|
| T1 | Cifrar las exportaciones con contraseña (ZIP AES-256 o contenedor cifrado) o exigir una ubicación cifrada por el SO; mostrar advertencia de clasificación antes de exportar | R1, R2 | P1 | Desarrollo + TI | Exportar una tabla con datos de prueba y comprobar que el archivo no se abre sin clave | No implementado |
| T2 | Escribir exportaciones en un directorio temporal con permisos `600`, ofrecer “guardar en ubicación segura” y borrar temporales al cerrar o tras un tiempo configurable | R1, R15 | P1 | Desarrollo | Prueba de exportación y cierre; verificar ausencia de temporales | No implementado |
| T3 | Cifrar la contraseña de `conexiones.json` (PBKDF2 + AES-GCM, salt e IV por registro) y migrar archivos legados; usar llavero del SO cuando exista | R7, R8 | P1 | Desarrollo | Leer el archivo y comprobar que no contiene la contraseña en claro; ida y vuelta | No implementado (#1591 R1) |
| T4 | Crear `conexiones.json`, `favoritos.json`, su directorio y los logs con permisos `600`/`700` en POSIX y ACL restringida en Windows | R5, R7, R8 | P1 | Desarrollo | `stat -c '%a'` sobre archivo y directorio | No implementado (#1591 R2) |
| T5 | Enmascarar en logs contraseñas, `password=`, URL completa, rutas de exportación y valores de error; no registrar SQL completo fuera de depuración explícita | R5, R6 | P1 | Desarrollo | Revisar muestra de log tras errores simulados; prueba con secreto conocido | Parcial (sin enmascarado) |
| T6 | Unificar `java.util.logging` en SLF4J/Logback y eliminar la URL completa del `SEVERE` de `ConnectionProvider` | R5, R6 | P1 | Desarrollo | Provocar error de conexión y comprobar el destino y el contenido | No implementado (#1591 R6) |
| T7 | No persistir el historial por defecto; si se persiste, cifrarlo, limitar retención y redactar literales; borrar al cerrar sesión o al bloquear el equipo | R3, R4 | P2 | Desarrollo | Inspeccionar disco tras usar el historial; comprobar borrado | Parcial (hoy en memoria) |
| T8 | Añadir “Limpiar sesión” que vacíe resultados, historial y credenciales en memoria, y bloqueo automático por inactividad | R3, R10 | P2 | Desarrollo | Prueba de inactividad y verificación de memoria/UI | No implementado |
| T9 | Redactar literales en la vista del historial (mostrar forma de la consulta, no valores) y permitir copiar solo bajo confirmación | R3, R9 | P2 | Desarrollo | Verificar que un `WHERE dni = '...'` no muestra el valor | No implementado |
| T10 | Neutralizar fórmulas en CSV (`=`, `+`, `-`, `@`, tabulador, `\r`) sin alterar números | R12 | P2 | Desarrollo | Abrir CSV generado y comprobar que no se ejecuta fórmula | No implementado (#1593 S1) |
| T11 | Escribir exportaciones en temporal y mover al final; capturar errores sin dejar archivos parciales | R1, R15 | P2 | Desarrollo | Forzar fallo a mitad y comprobar que no queda archivo parcial | No implementado (#1593 S9) |
| T12 | Registrar auditoría local mínima de exportaciones (fecha, usuario del SO, ruta o hash, filas) sin incluir datos personales | R14 | P2 | Desarrollo + TI | Revisar el registro tras exportar; comprobar ausencia de PII | No implementado |
| T13 | En modo portable, mostrar advertencia bloqueante y exigir volumen cifrado; no guardar credenciales reales por defecto | R8 | P2 | Desarrollo | Probar `portable.flag` en USB y verificar aviso y comportamiento | No implementado |
| T14 | Forzar TLS en conexiones remotas y advertir si `usarSSL` está desactivado | R7 | P2 | Desarrollo | Conectar sin TLS y comprobar advertencia; revisar URL | Parcial (#1590 M8) |
| T15 | Excluir `~/.chuspadb` y `~/.ChuspaDB` de sincronización en nube y de perfiles móviles; documentar la exclusión | R2, R11 | P2 | TI | Revisar política de sincronización y configuración del equipo | No implementado |
| T16 | Caducar logs y temporales según la tabla de retención; incluir limpieza al cerrar sesión | R5, R15 | P3 | Desarrollo + TI | Comprobar que no quedan archivos fuera de plazo | Parcial (Logback 14 días) |
| T17 | Actualizar drivers y dependencias; revisar avisos de seguridad antes de leer nuevos formatos | R6, R12 | P3 | Desarrollo | Análisis de dependencias en CI | Parcial (#1590 M15) |
| T18 | Añadir una comprobación en CI que detecte secretos, `password` en claro y logging de SQL | R5, R7 | P3 | Desarrollo | Pipeline falla con un caso de prueba | No implementado |

### 9.2 Controles organizativos

| ID | Medida | Riesgos | Prioridad | Responsable | Verificación |
|---|---|---|---|---|---|
| O1 | Política de uso aceptable del laboratorio: prohibir datos personales reales en equipos compartidos salvo autorización y controles P1 | R1–R15 | P1 | Dirección + privacidad | Política publicada y firmada por usuarios |
| O2 | Usar datos sintéticos, anonimizados o seudonimizados en prácticas y demostraciones | R1, R3, R9 | P1 | Docentes | Guiones de práctica con datasets de prueba |
| O3 | Cuentas nominales por estudiante y por docente; prohibir cuentas locales o de base de datos compartidas | R3, R7, R10, R14 | P1 | TI + DBA | Inventario de cuentas y revisión trimestral |
| O4 | Cifrado de disco (BitLocker, LUKS, FileVault) y bloqueo automático en todos los equipos del laboratorio | R1, R7, R10, R11 | P1 | TI | Inventario de equipos con cifrado activo |
| O5 | Aviso de privacidad y advertencia de exportación dentro de la aplicación o en la guía de laboratorio | R1, R2 | P1 | Desarrollo + privacidad | Texto aprobado y visible antes de exportar |
| O6 | Procedimiento de limpieza al finalizar cada sesión: cerrar ChuspaDB, borrar exportaciones temporales, vaciar historial y bloquear el equipo | R1, R3, R10 | P1 | Docentes + TI | Checklist firmado o registro de limpieza |
| O7 | Retención y borrado documentados: exportaciones temporales (≤ 30 días), logs (14 días), perfiles al finalizar el curso | R11, R15 | P2 | TI + privacidad | Revisión semestral de archivos y respaldos |
| O8 | Formación breve a estudiantes y docentes sobre datos personales, exportaciones, USB y sesiones compartidas | R1–R15 | P2 | Privacidad + docentes | Asistencia y evaluación |
| O9 | Procedimiento de incidentes y brechas: contacto, contención, evaluación y notificación a la autoridad si corresponde | R1, R7, R14 | P2 | Privacidad + TI | Simulación anual y registro de incidentes |
| O10 | Acuerdo de confidencialidad y acceso mínimo para soporte y administradores; registro de accesos | R5, R11, R14 | P2 | TI + RR. HH. | Auditoría de accesos |
| O11 | Revisar la DPIA antes de añadir historial persistente, telemetría, sincronización, nube, IA o nuevos formatos de exportación | R3, R4 | P2 | Privacidad + desarrollo | Cambio documentado y aprobación |
| O12 | Inventario y baja segura de equipos y medios: borrado certificado, destrucción de discos y retirada de USB | R11, R15 | P3 | TI | Certificados de borrado y actas de baja |
| O13 | Restringir la impresión y el envío por correo de exportaciones con datos personales; usar canales aprobados | R1, R2 | P3 | TI + privacidad | Política de impresión y correo |
| O14 | Designar un responsable de privacidad para aprobar esta DPIA y revisar el riesgo residual | Todos | P1 | Institución | Acta de aprobación |

### 9.3 Implementación mínima antes de datos reales

Para usar ChuspaDB con datos personales reales en un laboratorio compartido, como mínimo deben estar operativos:

- T3, T4 y T6 (credenciales cifradas, permisos restrictivos y logging saneado).
- T1, T2 y T5 (exportaciones cifradas o en ubicación segura, temporales y logs sin datos).
- T7, T8 y T9 (historial no persistente, limpieza de sesión y redacción).
- O1, O2, O3, O4 y O6 (política, datos sintéticos, cuentas nominales, cifrado de disco y limpieza).
- Un aviso de privacidad y un procedimiento de incidentes (O5, O9).

Si no se pueden implantar, el laboratorio debe limitarse a datos sintéticos y tratar cualquier exportación como si contuviera datos personales.

## 10. Derechos de las personas y gestión de incidentes

### 10.1 Derechos

| Derecho | Cómo se ejerce en el contexto local | Dificultad actual |
|---|---|---|
| Acceso | Localizar `conexiones.json`, `favoritos.json`, logs y exportaciones del perfil | Media; no hay inventario central |
| Rectificación | Corregir el dato en la base de datos de origen; los archivos locales son copias | Media; hay que localizar todas las copias |
| Supresión | Borrar archivos locales, historial y exportaciones; borrar en respaldos según política | Alta; el borrado local no elimina respaldos |
| Limitación | Usar cuentas de solo lectura y evitar exportaciones | Media; depende de la base |
| Oposición | No usar ChuspaDB para esa finalidad o restringir el acceso | Baja |
| Portabilidad | Exportar en CSV/JSON bajo solicitud | Baja, pero sin garantías de formato seguro |

La institución debe documentar un procedimiento para localizar y borrar copias locales, y explicar a las personas que ChuspaDB no centraliza sus datos.

### 10.2 Incidentes

Un incidente puede ser: pérdida de un USB con exportaciones, acceso de un tercero a una sesión abierta, filtración de un CSV, lectura de `conexiones.json` o exposición de logs. El procedimiento debe incluir:

1. Contener: retirar el medio, cerrar sesiones, rotar credenciales y aislar el equipo.
2. Evaluar: qué datos, cuántas personas, si hay categorías especiales y si el riesgo es alto.
3. Notificar: a la oficina de privacidad y, si corresponde, a la autoridad de control y a las personas afectadas.
4. Corregir: aplicar las medidas de la sección 9 y actualizar esta DPIA.
5. Registrar: fecha, causa, alcance, medidas y lecciones aprendidas.

## 11. Riesgo residual y decisión

### 11.1 Riesgo residual con controles P1

| Escenario | Inherente | Residual con P1 | Comentario |
|---|---|---|---|
| Exportaciones | Crítica | Media | Cifrado/ubicación segura y advertencia reducen la exposición; queda el riesgo del usuario que copia fuera |
| Credenciales y conexiones | Crítica | Media | Cifrado y permisos reducen la lectura casual; el malware o un administrador siguen siendo riesgo |
| Historial y sesión | Alta | Baja/Media | No persistencia, limpieza y bloqueo reducen la ventana |
| Logs | Alta | Baja/Media | Enmascarado y unificación reducen metadatos y datos accidentales |
| Favoritos | Alta | Media | Siguen persistiendo; requieren redacción y revisión |
| Modo portable | Alta | Media | Aviso y volumen cifrado; sigue siendo un medio extraíble |
| Respaldos y reimágenes | Alta | Media | Depende de TI y de la política de retención |

### 11.2 Decisión

- El tratamiento es **necesario y proporcionado** para la finalidad docente/administrativa si se aplican las medidas P1 y las condiciones organizativas.
- El riesgo residual es **medio**, no alto, siempre que se cumplan las condiciones de la sección 9.3 y se revise la DPIA antes de cualquier cambio de alcance.
- **No se requiere consulta previa a la autoridad de control** con las medidas propuestas; si la institución no puede implantar P1, el riesgo residual vuelve a ser alto y deberá evaluarse la consulta o suspender el uso con datos reales.
- Se recomienda que la oficina de privacidad **apruebe formalmente** esta DPIA y registre la decisión.

### 11.3 Condiciones de aprobación

1. Aprobar y publicar la política de uso del laboratorio (O1) y el aviso de privacidad (O5).
2. Implantar T3, T4 y T6 antes de permitir conexiones a bases con datos reales.
3. Implantar T1 y T2 antes de permitir exportaciones con datos reales.
4. Confirmar que el historial no se persiste y que la sesión se limpia al cerrar (T7, T8).
5. Verificar cifrado de disco y cuentas nominales en todos los equipos del laboratorio (O3, O4).
6. Nombrar un responsable de privacidad y un procedimiento de incidentes (O9, O14).

## 12. Seguimiento y revisión

| Elemento | Frecuencia | Responsable |
|---|---|---|
| Revisión de la DPIA | Anual o ante cambio de alcance | Privacidad + desarrollo |
| Auditoría de permisos y archivos | Semestral | TI |
| Revisión de logs y retención | Trimestral | TI |
| Inventario de exportaciones y medios | Semestral | Laboratorio |
| Formación de usuarios | Anual | Privacidad + docentes |
| Simulación de incidente | Anual | Privacidad + TI |
| Revisión de dependencias y drivers | Cada release | Desarrollo |

Disparadores de revisión: nueva persistencia del historial, telemetría, sincronización en la nube, nuevos formatos de exportación, integración con IA, cambio de sede o de responsables, incidente de privacidad, cambio normativo.

Indicadores: número de exportaciones con datos reales, incidentes por sesión compartida, equipos sin cifrado, archivos fuera de retención, cuentas compartidas detectadas.

## 13. Referencias

- RGPD (UE) 2016/679, artículo 35 y considerandos 84–91.
- AEPD, *Guía práctica para las evaluaciones de impacto en la protección de los datos sujetas al RGPD*.
- ISO/IEC 29134:2017, *Guidelines for privacy impact assessment*.
- `security/modelo-amenazas.md` (#1590).
- `security/revisiones/credenciales-y-conexiones.md` (#1591).
- `security/revisiones/validacion-dml-y-generadores.md` (#1592).
- `security/revisiones/importadores-y-excel.md` (#1593).
- `docs/diccionario-datos.md`.
- `src/main/resources/logback.xml`.
- `src/main/java/edu/sisinf/estante/config/ConfiguracionApp.java`.
- `src/main/java/edu/sisinf/estante/dao/RepositorioConexionesJSON.java`.
- `src/main/java/edu/sisinf/estante/servicio/HistorialQuerys.java`.
- `src/main/java/edu/sisinf/estante/servicio/GestorFavoritos.java`.
- `src/main/java/edu/sisinf/estante/servicio/ExportadorCSV.java`, `ExportadorJSON.java`, `ExportadorExcel.java`.
- `src/main/java/edu/sisinf/estante/core/ConnectionProvider.java`.

## Anexo A: checklist de laboratorio

Antes de la práctica:

- [ ] El equipo tiene cifrado de disco y bloqueo automático.
- [ ] La cuenta es nominal, no compartida.
- [ ] Se usan datos sintéticos o anonimizados.
- [ ] `~/.chuspadb` y `~/.ChuspaDB` están excluidos de sincronización en nube.
- [ ] El destino de exportación es local, cifrado y no compartido.
- [ ] La conexión usa una cuenta de base de datos con privilegios mínimos.
- [ ] La conexión remota usa TLS.

Durante la práctica:

- [ ] No se dejan credenciales reales en modo portable.
- [ ] No se exportan datos personales a carpetas compartidas, USB sin cifrar ni correo.
- [ ] Se revisa que el historial no contenga datos reales antes de compartir pantalla.
- [ ] Se bloquea la sesión al ausentarse.

Al finalizar:

- [ ] Cerrar ChuspaDB y borrar exportaciones temporales.
- [ ] Vaciar el historial y los resultados.
- [ ] Cerrar sesión del sistema operativo.
- [ ] Registrar cualquier incidente o pérdida.

## Anexo B: verificación rápida en Linux

```bash
# Permisos de datos y logs (esperado tras T4: 700 y 600)
stat -c '%a %U:%G %n' ~/.chuspadb ~/.chuspadb/conexiones.json ~/.chuspadb/favoritos.json
stat -c '%a %U:%G %n' ~/.ChuspaDB/logs ~/.ChuspaDB/logs/chuspadb.log

# La contraseña no debe aparecer en claro (tras T3)
grep -c 'password' ~/.chuspadb/conexiones.json

# Buscar exportaciones recientes en el perfil (revisar y borrar)
find ~ -maxdepth 3 -type f \( -iname '*.csv' -o -iname '*.json' -o -iname '*.xlsx' \) -mtime -30 2>/dev/null

# Revisar si el historial se persistió por error
grep -Ril 'EntradaHistorial\|historial' ~/.chuspadb 2>/dev/null
```

## Anexo C: cambios que obligan a revisar esta DPIA

- Persistir el historial de consultas en disco.
- Añadir telemetría, analítica, sincronización o respaldo en la nube.
- Añadir exportación a nuevos formatos o a servicios externos.
- Añadir autenticación central, cuentas de usuario o perfiles compartidos.
- Incorporar IA, asistentes o generación automática de SQL.
- Cambiar la ubicación de `conexiones.json`, `favoritos.json` o los logs.
- Cambiar el modo portable o el comportamiento de cifrado.
- Cambiar la política de retención o de borrado.
- Producirse un incidente de privacidad o una brecha.
- Cambiar la normativa aplicable o las directrices de la autoridad de control.
