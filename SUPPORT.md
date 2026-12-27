# Guía de soporte de ChuspaDB

Gracias por utilizar ChuspaDB. Esta guía explica dónde buscar ayuda y qué información debes proporcionar al reportar un problema para facilitar su diagnóstico.

## 1. Antes de solicitar soporte

Antes de abrir un reporte, consulta la documentación disponible:

- [Manual de Usuario](docs/usuario/README.md): instalación, configuración, conexiones y uso de la aplicación.
- [Solución de problemas y preguntas frecuentes](docs/usuario/14-solucion-de-problemas-y-faq/README.md): errores habituales y posibles soluciones.
- [Runbook de operación y diagnóstico de motores JDBC](docs/runbook-operacion-motores.md): diagnóstico de conexiones y errores relacionados con SQLite, MySQL y PostgreSQL.

Si la documentación no resuelve tu problema, puedes abrir un reporte mediante las plantillas oficiales de GitHub.

## 2. Información que debes incluir en un reporte

Para que el equipo pueda reproducir y diagnosticar el problema, incluye:

- **Versión de Java:** versión del JDK instalado.
- **Sistema operativo:** nombre, versión y arquitectura.
- **Motor de base de datos:** SQLite, MySQL o PostgreSQL, indicando su versión.
- **Versión de ChuspaDB:** versión utilizada o identificador del commit, si corresponde.
- **Descripción del problema:** explica qué ocurrió y qué resultado esperabas.
- **Pasos para reproducirlo:** enumera las acciones necesarias para volver a provocar el error.
- **Mensaje de error y logs:** copia el mensaje completo y los fragmentos relevantes de los registros, ocultando cualquier dato sensible.

Si el problema está relacionado con una conexión JDBC, incluye también el tipo de conexión y la URL JDBC con las credenciales censuradas.

## 3. Protección de información sensible

**Nunca publiques contraseñas, credenciales, tokens, claves privadas ni datos de acceso en GitHub.**

**No adjuntes archivos `.db` privados ni bases de datos que contengan información personal, confidencial o sensible.**

Antes de compartir logs, capturas de pantalla o configuraciones:

- Elimina contraseñas y credenciales.
- Sustituye nombres de usuario, direcciones IP privadas y datos personales cuando sea necesario.
- Revisa que las URL JDBC no contengan contraseñas.
- Comparte únicamente fragmentos de logs necesarios para diagnosticar el problema.

Si necesitas proporcionar un ejemplo de base de datos, utiliza una copia ficticia o anonimizada que no contenga información real.

## 4. Plantillas para reportar problemas

Selecciona la plantilla que corresponda a tu caso:

- [Reporte de errores (Bug)](.github/ISSUE_TEMPLATE/bug.md)
- [Solicitud de funcionalidades (Feature)](.github/ISSUE_TEMPLATE/feature.md)
- [Tareas de mantenimiento (Chore)](.github/ISSUE_TEMPLATE/chore.md)
- [Documentación (Docs)](.github/ISSUE_TEMPLATE/docs.md)
- [Problemas de datos (Data)](.github/ISSUE_TEMPLATE/data.md)
- [Incidentes de seguridad (Security)](.github/ISSUE_TEMPLATE/security.md)
- [Pruebas (Test)](.github/ISSUE_TEMPLATE/test.md)

Para reportar una vulnerabilidad de seguridad, utiliza el procedimiento indicado en [SECURITY.md](security/SECURITY.md), evitando publicar detalles sensibles en una incidencia pública.

## 5. Qué esperar del proceso de soporte

El equipo revisará la información proporcionada y podrá solicitar datos adicionales para reproducir el problema.

Proporcionar información clara, pasos reproducibles y registros sin datos sensibles ayuda a resolver los reportes de manera más eficiente.

Gracias por contribuir a mejorar ChuspaDB.