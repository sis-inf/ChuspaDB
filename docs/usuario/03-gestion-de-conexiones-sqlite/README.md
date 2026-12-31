# Capítulo 03. Gestión de conexiones SQLite

## 1. Propósito y qué aprenderás en este capítulo

SQLite permite trabajar con bases de datos almacenadas en archivos
locales, sin necesidad de instalar o configurar un servidor.

En este capítulo aprenderás a:

- Crear una conexión SQLite.
- Utilizar un archivo de base de datos existente o crear uno nuevo.
- Probar y guardar una conexión.
- Abrir nuevamente una conexión guardada.
- Comprobar el funcionamiento de una conexión mediante consultas SQL.
- Reconocer las limitaciones actuales de edición y eliminación.

### Requisitos previos

- Tener ChuspaDB instalado y en funcionamiento.
- Disponer de una carpeta con permisos de lectura y escritura.
- Conocer la ubicación del archivo de base de datos, si ya existe.

SQLite no requiere host, puerto, usuario, contraseña ni un servidor
de bases de datos independiente.

## 2. Explicación detallada paso a paso

### 2.1. Abrir el diálogo de nueva conexión

Puedes abrir el diálogo de dos maneras:

1. Selecciona **Archivo > Nueva conexión...**.
2. Como alternativa, pulsa el botón **+** situado en la parte superior
   del panel izquierdo de conexiones.

Se abrirá el diálogo **Nueva conexión**.

### 2.2. Configurar una conexión SQLite

Completa los siguientes campos:

| Campo | Descripción |
| --- | --- |
| Nombre | Nombre que identifica la conexión dentro de ChuspaDB. |
| Motor | Selecciona SQLite. |
| Base de datos | Introduce la ruta completa del archivo `.db`. |

Al seleccionar SQLite, los campos Host, Puerto, Usuario, Password
y la opción Usar SSL quedan deshabilitados.

![Diálogo Nueva conexión configurado para SQLite con el nombre Académico SQLite](./captura-01-nueva-conexion-sqlite.png)

La captura muestra el formulario de nueva conexión con el motor SQLite
seleccionado, el nombre Académico SQLite y el campo Base de datos
preparado con una ruta local. También se observan los botones
Probar conexión, Guardar y Cancelar.

### 2.3. Seleccionar o crear un archivo de base de datos

En el campo **Base de datos**, escribe la ruta completa del archivo.

Por ejemplo, en Windows:

```text
C:\Users\Usuario\Documents\chuspadb-pruebas\academico.db
```

Adapta la ruta a tu equipo.

Si el archivo ya existe, SQLite intentará abrirlo. Si no existe,
SQLite puede crearlo al establecer la conexión, siempre que la carpeta
de destino exista y tenga los permisos necesarios.

En la versión examinada, la ruta se introduce manualmente en el campo
Base de datos; el diálogo no dispone de un selector de archivos.

### 2.4. Probar la conexión

1. Comprueba que el nombre y la ruta estén completos.
2. Pulsa **Probar conexión**.
3. Espera mientras ChuspaDB comprueba el acceso al archivo.
4. Verifica que aparezca el mensaje verde **Conexión exitosa**.

![Confirmación de prueba exitosa de la conexión Inventario SQLite](./captura-02-prueba-exitosa.png)

En esta captura se observa el formulario de Inventario SQLite y el
mensaje verde Conexión exitosa (5 ms). El tiempo indicado corresponde
a la prueba realizada y puede variar en otros equipos.

Si aparece un mensaje de error, revisa la ruta y los permisos antes
de continuar.

### 2.5. Guardar y abrir la conexión

1. Pulsa **Guardar**.
2. El diálogo se cerrará y la conexión aparecerá en el árbol lateral.
3. Localiza la conexión por su nombre.
4. Haz doble clic sobre la fila de la conexión.
5. Espera a que se establezca el acceso a la base de datos.
6. Comprueba que el nombre de la conexión aparezca junto al botón
   Limpiar del editor SQL.

![Ventana principal con Académico SQLite como conexión activa y las conexiones guardadas en el árbol lateral](./captura-03-conexion-activa.png)

La captura muestra las conexiones Académico SQLite e Inventario SQLite
guardadas en el panel izquierdo. En la parte superior del editor SQL
aparece Académico SQLite, lo que identifica la conexión activa.

La versión examinada muestra información adicional de las conexiones
en el árbol, además de sus nombres.

Al abrir una conexión SQLite, puede aparecer el esquema `main`.

### 2.6. Reconectar después de reiniciar ChuspaDB

Las conexiones guardadas se recuperan al iniciar la aplicación.

1. Cierra ChuspaDB.
2. Abre nuevamente la aplicación.
3. Localiza la conexión guardada en el panel izquierdo.
4. Haz doble clic sobre ella.
5. Comprueba que su nombre aparezca en el editor SQL.

No es necesario crear otra conexión para utilizar nuevamente
el mismo archivo de base de datos.

Si necesitas actualizar la lista de conexiones guardadas, utiliza
el botón de refresco situado junto al botón **+**.

### 2.7. Editar una conexión existente

En la versión de desarrollo examinada, la interfaz no dispone de
una acción integrada para editar conexiones guardadas.

Si necesitas utilizar otra ruta o cambiar el nombre de una conexión,
puedes crear una nueva configuración mediante el botón **+**.

Esta alternativa no modifica ni elimina la configuración anterior.

### 2.8. Eliminar una conexión

El panel izquierdo contiene un botón **−**, destinado a la eliminación.

Sin embargo, en la versión examinada, este botón todavía no tiene
una acción de eliminación integrada.

Por tanto, no es posible completar la eliminación de una conexión
guardada mediante la interfaz actual.

No elimines el archivo `.db` como sustituto de esta operación:
podrías perder los datos almacenados en él.

## 3. Ejemplos completos de principio a fin

### Ejemplo 1. Conexión Académico SQLite

**Objetivo:** crear y comprobar una conexión SQLite de uso académico.

**Datos de entrada:**

- Nombre: Académico SQLite.
- Motor: SQLite.
- Archivo: `academico.db`.
- Carpeta de trabajo: `Documents/chuspadb-pruebas`.

**Pasos:**

1. Abre ChuspaDB.
2. Pulsa el botón **+**.
3. Introduce el nombre Académico SQLite.
4. Selecciona SQLite como motor.
5. Introduce la ruta completa del archivo `academico.db`.
6. Pulsa **Probar conexión**.
7. Comprueba que la prueba sea exitosa.
8. Pulsa **Guardar**.
9. Haz doble clic sobre la conexión guardada.
10. Escribe la siguiente consulta en el editor SQL:

```sql
SELECT 1 AS conexion_activa;
```

Pulsa **Ejecutar (Ctrl+Enter)**.

**Resultado obtenido:**

| conexion_activa |
| ---: |
| 1 |

La consulta devuelve una fila con el valor `1`, confirmando que
ChuspaDB puede ejecutar consultas mediante la conexión seleccionada.

### Ejemplo 2. Conexión Inventario SQLite

**Objetivo:** configurar una segunda conexión y comprobar su acceso.

**Datos de entrada:**

- Nombre: Inventario SQLite.
- Motor: SQLite.
- Archivo: `inventario.db`.
- Carpeta de trabajo: `Documents/chuspadb-pruebas`.

**Pasos:**

1. Pulsa el botón **+** del panel izquierdo.
2. Introduce el nombre Inventario SQLite.
3. Selecciona SQLite.
4. Introduce la ruta completa del archivo `inventario.db`.
5. Pulsa **Probar conexión**.
6. Comprueba el mensaje de conexión exitosa.
7. Pulsa **Guardar**.
8. Haz doble clic sobre Inventario SQLite en el árbol lateral.
9. Comprueba que su nombre aparezca en el editor SQL.
10. Ejecuta la siguiente consulta:

```sql
SELECT 2 AS prueba_inventario;
```

**Resultado obtenido:**

| prueba_inventario |
| ---: |
| 2 |

La consulta devuelve una fila con el valor `2`, confirmando que
la segunda conexión permite ejecutar consultas correctamente.

Ambos ejemplos utilizan consultas de solo lectura que no modifican
el contenido de las bases de datos.

## 4. Errores frecuentes y consejos prácticos

- **El nombre de la conexión es obligatorio.**
  El campo Nombre está vacío. Introduce un nombre identificable.

- **El archivo de SQLite es obligatorio.**
  No se indicó una ruta. Completa el campo Base de datos.

- **No se pudo conectar.**
  Ruta incorrecta o permisos insuficientes. Comprueba que la carpeta exista y
  permita el acceso.

- **Los campos Host y Puerto están deshabilitados.**
  Se seleccionó SQLite. No es un error; SQLite no necesita estos parámetros.

- **No existe conexión activa.**
  No se abrió una conexión guardada. Haz doble clic sobre la conexión antes de
  ejecutar SQL.

- **El botón de eliminación no responde.**
  La acción todavía no está integrada. Conserva la configuración hasta que la
  función esté disponible.

- **No aparece una opción para editar.**
  La edición no está integrada en la interfaz examinada. Crea otra conexión con
  la configuración necesaria.

### Consejos prácticos

- Utiliza nombres descriptivos para distinguir tus conexiones.
- Guarda los archivos de bases de datos en carpetas conocidas.
- Realiza copias de seguridad periódicas de los archivos `.db`.
- Comprueba la conexión antes de guardarla.
- Evita mover o eliminar los archivos utilizados por conexiones guardadas.
- Recuerda que guardar una conexión no equivale a abrirla.

### Versión verificada

Los procedimientos y las capturas corresponden a la rama `dev`
de ChuspaDB, revisión `98f7607`.

Se revisaron el diálogo de nueva conexión, la configuración SQLite
y el comportamiento de la ventana principal.

Las limitaciones de edición y eliminación descritas corresponden
a dicha revisión.

## 5. Navegación del manual

- [Volver al índice del Manual de Usuario](../README.md).
- [Capítulo anterior: Interfaz principal y paneles](../02-interfaz-principal-y-paneles/README.md).
- [Capítulo siguiente: Gestión de conexiones MySQL y PostgreSQL](../04-gestion-de-conexiones-mysql-postgresql/README.md).
