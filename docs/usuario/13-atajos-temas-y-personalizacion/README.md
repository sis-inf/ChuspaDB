# Capítulo 13. Atajos de teclado, temas y personalización

## 1. Propósito y qué aprenderás en este capítulo

Este capítulo reúne tres cosas que mejoran tu trabajo diario con ChuspaDB: el **atajo de teclado** para ejecutar consultas, la **apariencia** de la aplicación y la **carpeta de configuración** donde se guardan tus conexiones, junto con la forma de respaldarla.

Al terminar sabrás:

- Qué atajo de teclado existe hoy y cómo usarlo.
- Qué tema visual ofrece la aplicación.
- Dónde guarda ChuspaDB tu información personal y qué contiene esa carpeta.
- Cómo hacer una copia de seguridad de tu perfil y cómo restaurarla.

**Requisitos previos**

- Tener ChuspaDB instalado y abierto al menos una vez ([capítulo 1](../01-instalacion-y-modo-portable/README.md)).
- Haber guardado al menos una conexión ([capítulo 3](../03-gestion-de-conexiones-sqlite/README.md)). Sin conexiones guardadas, la carpeta de configuración casi no tiene contenido.

---

## 2. Explicación paso a paso

### 2.1 Atajos de teclado

Actualmente ChuspaDB tiene **un solo atajo de teclado**, que funciona dentro del editor SQL:

| Acción | Windows | Linux | macOS |
| --- | --- | --- | --- |
| Ejecutar la consulta escrita en el editor SQL | `Ctrl` + `Enter` | `Ctrl` + `Enter` | `Control` + `Enter` (ver nota) |

> **Nota sobre macOS:** en macOS el atajo usa la tecla `Control`, no `Cmd`.

**Cómo usarlo**

1. Haz clic dentro del editor SQL para que el cursor parpadee ahí.
2. Escribe tu consulta.
3. Pulsa `Ctrl` + `Enter`. Es lo mismo que pulsar el botón **Ejecutar (Ctrl+Enter)** de la barra del editor: la consulta se ejecuta sin necesidad de usar el ratón.

El atajo solo funciona cuando el cursor está **dentro del editor SQL**. Si el foco está en otro panel (por ejemplo, el árbol de conexiones), no pasa nada.

Otros atajos habituales en herramientas parecidas, como `Ctrl` + `W`, `Ctrl` + `/`, `Ctrl` + `Espacio` o `F5`, **todavía no están disponibles** en ChuspaDB.

### 2.2 Tema visual

ChuspaDB usa un **tema claro fijo**: fondos claros y texto oscuro. **No existe un selector de tema** ni un tema oscuro. No busques una opción para cambiarlo en los menús: no está disponible en esta versión.

![Ventana principal de ChuspaDB con el tema claro aplicado y una consulta ejecutada](./captura-01-tema-claro.png)

*Captura 1. Ventana principal de ChuspaDB con el tema claro, después de ejecutar una consulta.* En la parte superior está la barra de menús con **Archivo**, **Sesión** y **Ayuda**. A la izquierda, el panel de conexiones muestra el árbol **Conexiones** con tu conexión abierta y, debajo, el esquema `main`. En el centro, el editor SQL contiene `SELECT 1;` y la barra superior indica el nombre de la conexión activa, **Tienda de prueba**. Debajo, el panel de resultados muestra el texto "1 filas (1 ms)", el botón **Exportar CSV...** y una tabla con una columna llamada `1` y una fila con el valor `1`. A la derecha, **Estadísticas de la sesión** refleja las consultas ejecutadas: total, exitosas, fallidas, tiempo promedio y máximo de filas devueltas. En la barra inferior se lee el nombre de la conexión, el tiempo y el número de filas. Todos los paneles usan fondos claros y texto oscuro.

### 2.3 La carpeta de configuración

ChuspaDB guarda tu información personal en una **carpeta oculta** dentro de tu carpeta de usuario. Se crea sola la primera vez que abres la aplicación.

| Cómo ejecutas ChuspaDB | Dónde está la carpeta |
| --- | --- |
| Instalación normal en Windows | `C:\Users\<tu usuario>\.ChuspaDB\` (Windows no distingue mayúsculas, así que también sirve escribir `.chuspadb`) |
| Instalación normal en Linux | `~/.chuspadb/` (en minúsculas) |
| Modo portable (con el archivo `portable.flag` junto al `.jar`) | `.chuspadb/` dentro de la misma carpeta que el `.jar` |

Dentro de la carpeta encontrarás:

| Elemento | Qué contiene |
| --- | --- |
| `conexiones.json` | Tus conexiones guardadas. **Puede incluir contraseñas** |
| `logs/` | Registros de funcionamiento de la aplicación, útiles para diagnosticar errores |

> `conexiones.json` aparece cuando guardas tu primera conexión. En versiones futuras pueden aparecer más archivos, por eso conviene respaldar siempre la carpeta completa.

En Linux los registros se guardan aparte, en `~/.ChuspaDB/logs/`, porque allí las mayúsculas y minúsculas cuentan y es otra carpeta distinta de `~/.chuspadb/`. En modo portable los registros también se quedan en el equipo y no viajan con la memoria USB.

**Cómo ver la carpeta oculta en Windows**

1. Abre el Explorador de archivos con `Win` + `E`.
2. Haz clic en la **barra de direcciones** (la barra larga del centro, no el cuadro de búsqueda), escribe `C:\Users\<tu usuario>\.ChuspaDB` y pulsa `Enter`.
3. Si quieres llegar navegando, entra en `C:\Users\<tu usuario>` y marca **Elementos ocultos** en la pestaña **Vista**.

![Carpeta .ChuspaDB abierta en el Explorador de archivos con conexiones.json y la carpeta logs](./captura-02-carpeta-configuracion.png)

*Captura 2. Carpeta de configuración de ChuspaDB en el Explorador de archivos.* En la barra de direcciones se lee la ruta `C:\Users\HP\.ChuspaDB`. En la lista, en vista de detalles, aparecen el archivo `conexiones.json`, que contiene tu conexión guardada, y la subcarpeta `logs`, que contiene los registros de la aplicación, cada uno con su fecha de modificación. El aspecto del Explorador depende de la configuración de Windows, no de ChuspaDB.

### 2.4 Cómo respaldar tu perfil de forma segura

Tu perfil son los archivos de la carpeta de configuración. Respaldarlos es copiar esa carpeta.

> **Cuida tus contraseñas.** Hoy las contraseñas de las conexiones se guardan **sin cifrar** dentro de `conexiones.json`. Quien tenga ese archivo puede leerlas. Por eso:
> - No envíes el respaldo por correo ni lo subas a servicios en la nube compartidos.
> - Guárdalo en un lugar que solo tú controles.
> - Si lo guardas en una memoria USB, no la dejes en equipos compartidos.
> - Borra las copias viejas que ya no necesites.

**Para respaldar**

1. Cierra ChuspaDB.
2. Copia la carpeta de configuración completa a un lugar seguro. Dale un nombre con la fecha, por ejemplo `respaldo-chuspadb-2026-12-10`.
3. Comprueba que la copia contiene los archivos esperados.

**Para restaurar**

1. Cierra ChuspaDB.
2. Copia los archivos del respaldo dentro de la carpeta de configuración, reemplazando los actuales.
3. Abre ChuspaDB y comprueba que tus conexiones aparecen.

**Respaldar antes de actualizar:** si cambias de versión de ChuspaDB, haz el respaldo primero. Los datos no se borran al actualizar el `.jar`, pero una copia evita sorpresas.

---

## 3. Ejemplos completos

### Ejemplo 1. Ejecutar una consulta con el teclado

**Datos de entrada**

- Una conexión SQLite de prueba llamada `Tienda de prueba`, guardada y abierta (ver el [capítulo 3](../03-gestion-de-conexiones-sqlite/README.md)).
- Consulta: `SELECT 1;`

**Pasos**

1. Abre ChuspaDB y comprueba que la barra del editor muestra el nombre de tu conexión (aquí, **Tienda de prueba**) y no "Sin conexión".
2. Haz clic dentro del editor SQL.
3. Escribe `SELECT 1;`.
4. Pulsa `Ctrl` + `Enter`.

**Resultado**

La consulta se ejecuta sin pulsar ningún botón. El panel de resultados muestra "1 filas (1 ms)" y una tabla con una columna llamada `1` y una fila con el valor `1`. La barra inferior muestra el nombre de la conexión, el tiempo y "1 filas", y en **Estadísticas de la sesión** aumenta en uno el contador de consultas exitosas.

### Ejemplo 2. Respaldar y restaurar tu perfil en Windows

**Datos de entrada**

- Una instalación normal con al menos una conexión guardada.
- Carpeta de destino del respaldo: el Escritorio, con el nombre `respaldo-chuspadb-2026-12-10`.

**Pasos**

1. Cierra ChuspaDB.
2. Abre PowerShell y ejecuta:

   ```powershell
   Copy-Item -Recurse "$env:USERPROFILE\.ChuspaDB" "$env:USERPROFILE\Desktop\respaldo-chuspadb-2026-12-10"
   ```

3. Comprueba el contenido:

   ```powershell
   Get-ChildItem "$env:USERPROFILE\Desktop\respaldo-chuspadb-2026-12-10"
   ```

   Debes ver el archivo `conexiones.json` y la carpeta `logs`.

4. Para simular una pérdida, cambia el nombre de la carpeta original:

   ```powershell
   Rename-Item "$env:USERPROFILE\.ChuspaDB" ".ChuspaDB-viejo"
   ```

   Abre ChuspaDB: tus conexiones no aparecen. Luego ciérrala.

5. La aplicación crea una carpeta nueva al abrirse. Bórrala y copia el respaldo en su lugar:

   ```powershell
   Remove-Item -Recurse -Force "$env:USERPROFILE\.ChuspaDB"
   Copy-Item -Recurse "$env:USERPROFILE\Desktop\respaldo-chuspadb-2026-12-10" "$env:USERPROFILE\.ChuspaDB"
   ```

   Antes de ejecutar `Remove-Item`, comprueba que tu respaldo del paso 2 existe.

6. Abre ChuspaDB.

**Resultado**

Tus conexiones guardadas vuelven a aparecer en la aplicación. Cuando confirmes que todo funciona, puedes borrar la carpeta `.ChuspaDB-viejo`.

---

## 4. Errores frecuentes y consejos prácticos

| Problema | Causa | Solución |
| --- | --- | --- |
| `Ctrl` + `Enter` no ejecuta la consulta | El cursor no está dentro del editor SQL | Haz clic dentro del editor y vuelve a pulsar el atajo |
| Aparece el mensaje "No existe conexión activa" al ejecutar | Ejecutaste la consulta sin tener una conexión abierta (la barra inferior dice "Sin conexión") | Pulsa **Aceptar**, abre o crea una conexión desde el panel de la izquierda y vuelve a pulsar `Ctrl` + `Enter` |
| Probé `F5`, `Ctrl` + `W` u otro atajo y no pasa nada | Esos atajos no existen todavía en ChuspaDB | Usa los botones y menús de la aplicación; solo `Ctrl` + `Enter` está disponible |
| No encuentro el selector de tema oscuro | ChuspaDB solo tiene tema claro | No hay nada que activar; esta opción no está disponible en esta versión |
| No veo la carpeta de configuración en Windows | Es una carpeta oculta, o escribiste la ruta en el cuadro de búsqueda en vez de la barra de direcciones | Escribe la ruta en la barra de direcciones, o activa **Elementos ocultos** en la pestaña **Vista** |
| En Linux no encuentro la carpeta | El nombre distingue mayúsculas y minúsculas | Busca `~/.chuspadb` (minúsculas) para tus conexiones. Los registros están aparte, en `~/.ChuspaDB/logs/` |
| Al crear `portable.flag` mis conexiones desaparecieron | El modo portable empieza con una carpeta vacía y no usa la del usuario | Copia `conexiones.json` a la carpeta `.chuspadb` junto al `.jar` (ver capítulo 1) |
| Restauré el respaldo y no cambió nada | ChuspaDB estaba abierto o se copió a otra carpeta | Cierra la aplicación, revisa que la carpeta correcta sea la de tu modo (normal o portable) y copia de nuevo |

![Mensaje "No existe conexión activa" al ejecutar una consulta sin conexión](./captura-03-error-sin-conexion.png)

*Captura 3. Error al ejecutar sin conexión.* El editor contiene `SELECT 1;`, y al pulsar `Ctrl` + `Enter` aparece el diálogo **Sin conexión** con el texto "No existe conexión activa" y la indicación "Abra una conexión primero". En la barra inferior se lee "Sin conexión".

**Consejos**

- Haz un respaldo antes de actualizar ChuspaDB o de limpiar tu equipo.
- Trata `conexiones.json` como un archivo sensible mientras las contraseñas no estén cifradas.
- Respalda con la aplicación cerrada para no copiar archivos a medio escribir.

---

## 5. Navegación del manual

- [Índice del manual](../README.md)
- Capítulo anterior: [12. Importación desde CSV y JSON](../12-importacion-csv-json/README.md)
- Capítulo siguiente: [14. Solución de problemas y preguntas frecuentes](../14-solucion-de-problemas-y-faq/README.md)