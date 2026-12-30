# Glosario de localización ES/EN de ChuspaDB

Este glosario fija la traducción oficial al español de los términos técnicos de SQL y de la interfaz gráfica de ChuspaDB. Su objetivo es que todos los colaboradores traduzcan cada concepto de la misma forma.

Es la referencia directa para redactar los valores de `messages_es.properties` (columna «Traducción oficial») y `messages_en.properties` (columna «Término en inglés»).

## Cómo usar este glosario

- Al escribir o revisar un texto visible de la interfaz, buscar el término en la tabla y usar la traducción oficial.
- No usar los términos de la columna «Términos a evitar», aunque sean correctos en otros contextos.
- Si un concepto no está en la tabla, proponerlo en un issue antes de usar una traducción nueva.
- Este glosario rige los textos visibles de la interfaz. Las definiciones de los conceptos siguen en `docs/glosario.md`, que puede usar sinónimos como «registro» o «controlador» al explicar un término.
- Los términos se escriben con minúscula inicial dentro de una frase y con mayúscula inicial al comienzo de una etiqueta, un botón o un título.

## Términos SQL y de base de datos

| Término en inglés | Traducción oficial | Términos a evitar | Contexto de uso |
| --- | --- | --- | --- |
| column | columna | campo | Estructura de una tabla y encabezados de la tabla de resultados. |
| constraint | restricción | constraint, regla | Definición de tablas y mensajes de error de integridad. |
| data type | tipo de dato | data type, formato | Columna «Tipo» del detalle de una tabla. |
| database | base de datos | BD, database, BBDD | Etiqueta «Base de datos:» del diálogo de conexión y árbol de esquemas. |
| database engine | motor de base de datos | engine, gestor, servidor | Selector «Motor:» del diálogo de conexión (MySQL, PostgreSQL, SQLite). |
| driver | driver | driver JDBC (cuando el contexto ya es JDBC) | Mensajes sobre el driver del motor; se conserva en inglés como término de la interfaz. |
| foreign key | clave foránea | llave foránea, clave externa | Detalle de una tabla y mensajes de integridad referencial. |
| index | índice | index | Documentación y mensajes sobre la estructura de una tabla. |
| primary key | clave primaria | llave primaria | Detalle de una tabla. En sentencias SQL se escribe `PRIMARY KEY`. |
| query | consulta | query, petición, solicitud | Editor SQL, historial y estadísticas de la sesión. |
| record | registro | record | Solo en documentación; en la interfaz se usa «fila». |
| result set | resultado | result set, resultset | Panel de resultados. `ResultSet` se conserva solo como nombre de clase JDBC. |
| row | fila | renglón, registro (en la interfaz) | Tabla de resultados y opción «Máximo de filas retornadas». |
| schema | esquema | schema | Árbol de esquemas y buscador de tablas. |
| statement | sentencia | statement, instrucción | Mensajes del editor SQL sobre la sentencia ejecutada. |
| stored procedure | procedimiento almacenado | stored procedure, rutina | Documentación y mensajes sobre objetos del motor. |
| table | tabla | table | Árbol de esquemas y mensaje «Selecciona una tabla». |
| transaction | transacción | transaction | Documentación y mensajes de commit o rollback. |
| trigger | disparador | trigger, gatillo | Documentación y mensajes sobre objetos del motor. |
| view | vista | view | Árbol de esquemas. |

## Términos de conexión

| Término en inglés | Traducción oficial | Términos a evitar | Contexto de uso |
| --- | --- | --- | --- |
| connection | conexión | enlace, sesión | Diálogo «Nueva conexión» y barra de estado («Sin conexión»). |
| connection string | cadena de conexión | connection string, URL | Documentación y mensajes de error de conexión. |
| host | host | servidor, anfitrión | Etiqueta «Host:» del diálogo de conexión. |
| password | contraseña | password, clave | Etiqueta del campo de contraseña del diálogo de conexión. |
| port | puerto | port | Etiqueta «Puerto:» del diálogo de conexión. |
| test connection | probar conexión | testear conexión, verificar conexión | Botón «Probar conexión». |
| timeout | tiempo de espera | timeout | Mensajes de error cuando el motor no responde. |
| user | usuario | user, login | Etiqueta «Usuario:» del diálogo de conexión. |

## Términos de la interfaz

| Término en inglés | Traducción oficial | Términos a evitar | Contexto de uso |
| --- | --- | --- | --- |
| about | acerca de | sobre, información | Menú «Ayuda > Acerca de...». |
| cancel | cancelar | anular, abortar | Botones de diálogos. |
| clear | limpiar | borrar, vaciar | Botones «Limpiar» y «Limpiar estadísticas». |
| export | exportar | descargar, guardar como | Menú «Exportar CSV...» y diálogos de exportación. |
| favorite | favorito | marcador, bookmark | Consultas guardadas por el usuario para reutilizarlas (`GestorFavoritos`). |
| file | archivo | fichero | Menú «Archivo». |
| help | ayuda | soporte | Menú «Ayuda». |
| history | historial | historia, log | Panel de historial (hoy «Historial de queries», ver notas al final). |
| import | importar | cargar, subir | Importación de archivos CSV o JSON. |
| quit | salir | cerrar, exit | Menú «Archivo > Salir». |
| ready | listo | preparado, ok | Estado «Listo» del panel de resultados. |
| run | ejecutar | correr, lanzar | Botón «Ejecutar (Ctrl+Enter)» del editor SQL. |
| save | guardar | grabar, salvar | Botones de diálogos y de favoritos. |
| search | buscar | filtrar, encontrar | Campo «Buscar tablas o esquemas...». |
| session | sesión | session | Estadísticas de la sesión y menú «Sesión». |
| settings | configuración | ajustes, preferencias, settings | Opciones generales de la aplicación. |
| status bar | barra de estado | status bar | Parte inferior de la ventana principal. |
| syntax highlighting | resaltado de sintaxis | coloreado, highlighting | Editor SQL. |

## Palabras que no se traducen

Estas palabras se escriben igual en `messages_es.properties` y en `messages_en.properties`:

- **Palabras reservadas de SQL:** `SELECT`, `INSERT`, `UPDATE`, `DELETE`, `CREATE`, `DROP`, `ALTER`, `WHERE`, `JOIN`, `NULL`, `PRIMARY KEY`, `FOREIGN KEY`, `COMMIT`, `ROLLBACK`. Se escriben en mayúsculas, sin comillas de texto y sin traducir, porque son parte de la sintaxis.
- **Siglas técnicas:** SQL, DDL, DML, JDBC, CSV, JSON, URL.
- **Nombres de productos:** ChuspaDB, MySQL, PostgreSQL, SQLite, JavaFX, Java.
- **Atajos de teclado:** `Ctrl+Enter` y demás combinaciones de `docs/atajos-teclado.md`, tal como las muestra la interfaz.
- **Valores que vienen del motor:** nombres de tablas, columnas, esquemas y tipos de dato del motor (por ejemplo `VARCHAR` o `INTEGER`).

## Notas sobre la interfaz actual

- Algunas etiquetas de los archivos FXML usan todavía «queries» («Historial de queries», «Total de queries:»). Según este glosario, el término oficial es «consulta»; el cambio se hace cuando esas etiquetas pasen a `messages_es.properties`.
- La etiqueta «Password:» del diálogo de conexión corresponde a «Contraseña:» en español.
