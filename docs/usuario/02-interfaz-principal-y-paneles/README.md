# Capítulo 02 — Recorrido por la interfaz principal

> **Estado del capítulo:** borrador pendiente de validación práctica.
> La descripción se basa en los archivos FXML y los controladores de
> la rama `dev`. Actualmente existe un error de arranque relacionado
> con el editor SQL que impide verificar la interfaz en ejecución.

## 1. Propósito y qué aprenderás en este capítulo

Este capítulo presenta las principales zonas de trabajo de ChuspaDB
y explica cómo utilizarlas para administrar conexiones, escribir
consultas SQL e interpretar sus resultados.

Al finalizar este capítulo podrás:

- Identificar las principales zonas de la ventana.
- Reconocer las opciones del menú principal.
- Localizar las conexiones disponibles.
- Escribir consultas en el editor SQL.
- Interpretar los resultados de una consulta.
- Reconocer los indicadores de la barra de estado.
- Consultar la información complementaria de una sesión.

### Requisitos previos

- Tener ChuspaDB instalado y en condiciones de iniciar.
- Disponer de una base de datos SQLite de prueba.
- Conocer las operaciones básicas de SQL.
- Haber revisado el capítulo de instalación.

## 2. Explicación detallada paso a paso

La interfaz principal está organizada en diferentes zonas que
permiten acceder a las herramientas de administración y consulta
de bases de datos.

### 2.1. Menú principal y herramientas

El menú principal se encuentra en la parte superior de la ventana.

| Menú | Opción | Finalidad |
| --- | --- | --- |
| Archivo | Nueva conexión... | Abrir el formulario de conexión. |
| Archivo | Salir | Cerrar la aplicación. |
| Sesión | Limpiar estadísticas | Reiniciar las estadísticas de la sesión. |
| Ayuda | Acerca de... | Consultar información de la aplicación. |

Para registrar una conexión:

1. Abre el menú **Archivo**.
2. Selecciona **Nueva conexión...**.
3. Introduce los datos correspondientes al motor de base de datos.
4. Utiliza **Probar conexión** para comprobar los datos.
5. Utiliza **Guardar** para registrar la conexión.

El formulario y sus acciones están definidos en el código fuente.
Su funcionamiento permanece pendiente de comprobación práctica.

### 2.2. Panel lateral de conexiones

El panel lateral izquierdo contiene el árbol de conexiones.

En la parte superior se encuentran los siguientes botones:

| Botón | Finalidad |
| --- | --- |
| `+` | Crear una conexión. |
| `↺` | Actualizar las conexiones. |
| `−` | Eliminar una conexión seleccionada. |

El panel también dispone de un campo de búsqueda que permite
filtrar los elementos del árbol.

Para localizar una conexión:

1. Identifica el nodo **Conexiones**.
2. Busca el nombre de la conexión registrada.
3. Si existen varias conexiones, utiliza el campo de búsqueda.
4. Haz doble clic sobre la conexión que deseas abrir.
5. Espera a que finalice el proceso de conexión.

Durante la carga pueden aparecer mensajes como `(conectando...)`
o `(cargando...)`.

La disponibilidad de los nodos de tablas y su integración con
otros paneles debe comprobarse cuando la aplicación pueda iniciar.

### 2.3. Editor SQL

El editor SQL ocupa la zona central de trabajo y permite escribir
sentencias para consultar la base de datos.

Sus controles principales son:

| Control | Finalidad |
| --- | --- |
| Ejecutar (Ctrl+Enter) | Ejecutar el contenido del editor. |
| Limpiar | Borrar el texto del editor. |
| Indicador de conexión | Identificar la conexión activa. |
| Área de edición | Escribir las sentencias SQL. |

Para preparar una consulta:

1. Comprueba que existe una conexión activa.
2. Haz clic dentro del editor.
3. Escribe una sentencia SQL.
4. Pulsa **Ejecutar (Ctrl+Enter)**.
5. Espera a que se procese la consulta.
6. Revisa el panel de resultados.

También puedes utilizar la combinación `Ctrl+Enter` desde el editor.

El controlador contempla el resaltado de palabras reservadas,
cadenas de texto y comentarios SQL.

El botón **Limpiar** borra el contenido del editor. Esta acción
no equivale a eliminar registros de la base de datos.

### 2.4. Visor de resultados

El visor de resultados se encuentra debajo del editor SQL.

Su función es presentar los datos devueltos por las consultas.

Cuando se procesa una consulta de lectura, el controlador prepara:

- Las columnas correspondientes al resultado.
- Las filas obtenidas de la base de datos.
- La cantidad de filas retornadas.
- El tiempo empleado en milisegundos.

El estado inicial definido en el FXML es **Listo**.

El formato previsto para una consulta de lectura es
`N filas (T ms)`, donde `N` representa la cantidad de filas
y `T` representa el tiempo de ejecución.

El botón **Exportar CSV...** permite exportar resultados de lectura.
Inicialmente se encuentra deshabilitado.

Las operaciones de escritura tienen un formato de estado diferente:
`N filas afectadas (T ms)`.

### 2.5. Paneles auxiliares

El proyecto incluye componentes destinados a presentar estadísticas,
historial de consultas e información de tablas.

Su disponibilidad y ubicación definitiva dentro de la ventana
deben verificarse durante la ejecución de ChuspaDB.

#### Estadísticas de la sesión

El panel de estadísticas contempla los siguientes indicadores:

| Indicador | Significado |
| --- | --- |
| Total de queries | Cantidad total de consultas registradas. |
| Queries exitosas | Consultas completadas correctamente. |
| Queries fallidas | Consultas que presentaron errores. |
| Tiempo promedio (ms) | Tiempo promedio de ejecución. |
| Máximo de filas retornadas | Mayor cantidad de filas retornadas. |

Estos indicadores permiten conocer el comportamiento de las
consultas realizadas durante una sesión.

La opción **Sesión > Limpiar estadísticas** está destinada a
reiniciar las estadísticas.

#### Historial de consultas

El componente de historial está identificado con el título
**Historial de queries**.

Su finalidad es presentar las consultas registradas por la
aplicación. Incluye un botón denominado **Limpiar**.

La integración de este componente con la ventana principal
permanece pendiente de validación.

#### Información de tablas

El componente de información de tablas contempla los siguientes
campos:

| Campo | Descripción |
| --- | --- |
| Nombre | Nombre de la columna. |
| Tipo | Tipo de dato SQL. |
| Nullable | Indica si admite valores nulos. |
| Default | Valor predeterminado de la columna. |

Su mensaje inicial es **Selecciona una tabla**.

La selección de tablas y la actualización de este panel deben
comprobarse durante la ejecución de la aplicación.

### 2.6. Barra de estado

La barra de estado está situada en la parte inferior de la ventana.

Permite identificar información relacionada con la conexión y
la ejecución de consultas.

| Elemento | Información |
| --- | --- |
| Conexión | Estado o descripción de la conexión. |
| Tiempo | Duración de la consulta en milisegundos. |
| Filas | Cantidad de filas asociadas al resultado. |
| Mensaje | Información complementaria del estado. |

El texto inicial de conexión es **Sin conexión**.

Después de ejecutar una consulta, el controlador contempla
formatos como `Filas: N` y `Tiempo: T ms`.

Los valores reales dependen de la consulta ejecutada.

### 2.7. Capturas de referencia

Las siguientes capturas están pendientes debido al error de
arranque de la versión revisada de `dev`.

<!-- Pendiente: captura-01-ventana-principal.png -->
<!-- Pendiente: captura-02-panel-lateral-editor.png -->
<!-- Pendiente: captura-03-barra-estado.png -->

| Captura pendiente | Elementos que deberá mostrar |
| --- | --- |
| Ventana principal | Interfaz completa conectada a SQLite. |
| Panel lateral y editor | Conexión activa, árbol y consulta SQL. |
| Barra de estado | Conexión, tiempo y cantidad de filas. |

Las imágenes deberán obtenerse de la aplicación en funcionamiento,
sin modificaciones locales de los componentes de la interfaz.

## 3. Ejemplos completos de principio a fin

Los siguientes ejemplos utilizan el esquema académico disponible
en `data/raw/seed_sqlite_academico.sql`.

Los datos esperados se determinaron a partir del contenido del
script. Los ejemplos todavía no fueron ejecutados en la interfaz
de ChuspaDB debido al error de arranque.

### Ejemplo 1. Consultar las carreras registradas

**Objetivo:** reconocer el editor SQL, el visor de resultados
y la barra de estado.

#### Datos de entrada

Una base SQLite inicializada con el esquema académico del proyecto.

#### Procedimiento previsto

1. Inicia ChuspaDB.
2. Registra una conexión SQLite hacia la base académica.
3. Abre la conexión mediante el árbol lateral.
4. Escribe la siguiente consulta en el editor SQL:

   ```sql
   SELECT id, codigo, nombre
   FROM carreras
   ORDER BY id;
   ```

5. Pulsa **Ejecutar (Ctrl+Enter)**.
6. Revisa las columnas y filas del visor de resultados.
7. Comprueba la información de la barra de estado.

#### Resultado esperado

| id | codigo | nombre |
| --- | --- | --- |
| 1 | ING-SIS | Ingeniería de Sistemas |
| 2 | ING-IND | Ingeniería Industrial |
| 3 | MAT-APL | Matemática Aplicada |
| 4 | CON-AUD | Contaduría y Auditoría |

Se esperan tres columnas y cuatro filas.

El tiempo de ejecución deberá registrarse durante la prueba real.

**Resultado obtenido en ChuspaDB:** pendiente de validación.

### Ejemplo 2. Contar los estudiantes por carrera

**Objetivo:** ejecutar una consulta agrupada e interpretar
la cantidad de filas devueltas.

#### Datos de entrada del ejemplo 2

La misma base SQLite académica utilizada en el ejemplo anterior.

#### Procedimiento previsto del ejemplo 2

1. Comprueba que la conexión SQLite está activa.
2. Pulsa **Limpiar** en el editor SQL.
3. Escribe la siguiente consulta:

   ```sql
   SELECT carrera_id, COUNT(*) AS total_estudiantes
   FROM estudiantes
   GROUP BY carrera_id
   ORDER BY carrera_id;
   ```

4. Pulsa **Ejecutar (Ctrl+Enter)**.
5. Observa el resultado agrupado.
6. Revisa la cantidad de filas y el tiempo de ejecución.
7. Comprueba los indicadores de estadísticas disponibles.

#### Resultado esperado del ejemplo 2

| carrera_id | total_estudiantes |
| --- | --- |
| 1 | 4 |
| 2 | 2 |
| 3 | 1 |
| 4 | 1 |

Se esperan dos columnas y cuatro filas.

La suma de los estudiantes registrados es ocho.

**Resultado obtenido en ChuspaDB:** pendiente de validación.

## 4. Errores frecuentes y consejos prácticos

Los siguientes problemas y recomendaciones se identificaron
mediante la revisión del código fuente. Su comportamiento
en pantalla debe verificarse posteriormente.

| Problema | Posible causa | Recomendación |
| --- | --- | --- |
| Sin conexión | Sin conexión activa. | Abre una conexión. |
| Fallo de SQLite | Ruta o acceso incorrecto. | Revisa ruta y permisos. |
| Error SQL | Sentencia incorrecta. | Revisa sintaxis y tablas. |
| Sin registros | No hay coincidencias. | Revisa las condiciones. |
| CSV deshabilitado | Sin resultado de lectura. | Ejecuta un SELECT. |
| Elementos ocultos | Filtro activo en el árbol. | Borra la búsqueda. |

### Consejos prácticos

- Comprueba la conexión activa antes de ejecutar una consulta.
- Utiliza consultas SELECT para familiarizarte con la interfaz.
- Trabaja con una base de datos de prueba.
- Revisa los mensajes del visor de resultados.
- Utiliza `ORDER BY` cuando necesites un orden determinado.
- Evita ejecutar modificaciones sobre bases de datos importantes.

### Limitaciones de la validación actual

La revisión se realizó sobre el commit
`94d1d0fe8ac3196443290c41aeb444e76b2262c4` de `dev`.

Se identificaron los siguientes impedimentos:

- La compilación con JDK 17 falla por incompatibilidad con las
  dependencias JavaFX 27.0.1.
- La compilación con JDK 25 finaliza correctamente.
- El inicio de la aplicación falla al cargar `PanelEditorSQL.fxml`,
  durante la construcción del componente `CodeArea`.

Por este motivo, las capturas y la comprobación de los ejemplos
permanecen pendientes.

No se modificaron archivos fuente ni dependencias para elaborar
este capítulo.

## 5. Navegación del manual

- [Índice del manual de usuario](../README.md).
- [Capítulo anterior: Instalación y modo portable](../01-instalacion-y-modo-portable/README.md).
- [Capítulo siguiente: Gestión de conexiones SQLite](../03-gestion-de-conexiones-sqlite/README.md).

Los enlaces a los capítulos contiguos corresponden a la estructura
prevista del manual y deberán comprobarse cuando estén disponibles.
