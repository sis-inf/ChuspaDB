# Guía de despliegue corporativo y modo portátil de ChuspaDB

Guía para SysAdmin: cómo implementar ChuspaDB en laboratorios sin privilegios de administrador o en unidades USB.

## 1. Cómo funciona el modo portátil

ChuspaDB guarda sus datos (por ejemplo `conexiones.json`) en una carpeta oculta de configuración. Por defecto esa carpeta está en el directorio del usuario. En **modo portátil** se crea junto al `.jar`, así que la aplicación se puede copiar a una USB o a una carpeta sin instalar nada.

El modo portátil se activa cuando se cumplen **las dos** condiciones:

1. La aplicación se ejecuta desde un archivo `.jar` (con `java -jar`).
2. Existe un archivo llamado `portable.flag` en la **misma carpeta que el `.jar`**.

Detalles importantes:

- Solo se comprueba que el archivo exista. Su contenido no importa; se crea vacío.
- Si se ejecuta con `mvn javafx:run` o desde el IDE, el modo portátil **nunca** se activa, aunque exista `portable.flag`.
- Cada vez que se inicia, la aplicación decide el modo de nuevo: no recuerda el modo anterior.

## 2. Estructura de carpetas

```text
ChuspaDB/                          <- carpeta que se copia a la USB o al equipo
├── chuspadb-0.1.0-shaded.jar      <- ejecutable
├── portable.flag                  <- archivo vacío que activa el modo portátil
└── .chuspadb/                     <- la app la crea cuando la necesita
    └── conexiones.json            <- conexiones guardadas (y demás archivos de la app)
```

> El nombre de la carpeta oculta es `.chuspadb` (minúsculas). En Linux los nombres distinguen mayúsculas y minúsculas.

## 3. Precedencia entre la carpeta del usuario y `portable.flag`

| Situación | Carpeta de datos que usa la app |
|---|---|
| `.jar` + `portable.flag` junto al `.jar` | `<carpeta del .jar>/.chuspadb/` (modo portátil) |
| `.jar` sin `portable.flag` | `~/.chuspadb/` (carpeta del usuario, modo estándar) |
| `mvn javafx:run` o IDE (con o sin flag) | `~/.chuspadb/` (modo estándar) |

Con `portable.flag` presente, el modo portátil **gana siempre**. La app no lee ni modifica el `conexiones.json` de la carpeta del usuario, aunque ya exista con datos (los logs sí se siguen escribiendo ahí, ver más abajo). Los dos modos no se mezclan: el modo portátil empieza vacío si no se le copian los datos.

### Los logs no se mueven

En modo portátil solo cambia la carpeta de datos. Los logs se siguen escribiendo en `~/.ChuspaDB/logs/` (en Windows, `C:\Users\<usuario>\.ChuspaDB\logs\`), porque la configuración de logging no conoce el modo portátil. En un equipo compartido o de laboratorio, los logs quedan en el equipo y no viajan con la USB. Para guardarlos junto al ejecutable se necesita un `logback.xml` externo; ver [logging-y-diagnostico-logback.md](logging-y-diagnostico-logback.md).

## 4. Permisos mínimos

No hace falta ser administrador ni usar `sudo`. Se necesita:

| Recurso | Permiso mínimo |
|---|---|
| Carpeta del `.jar` | Lectura, y **escritura** (la app crea ahí `.chuspadb/`) |
| `.chuspadb/` y `conexiones.json` | Lectura y escritura |
| Java (JRE/JDK) | Instalado en el equipo o disponible en el PATH del usuario |

Si la carpeta del `.jar` es de solo lectura, la aplicación no podrá crear `.chuspadb/` y fallará al iniciar. Esto pasa en unidades USB protegidas contra escritura y en carpetas del sistema como `C:\Program Files`.

> **Seguridad:** `conexiones.json` puede contener credenciales de conexión a bases de datos. Si usas una USB, trátala como un dispositivo sensible y no la dejes en equipos compartidos. Ver [politica-cifrado-credenciales.md](politica-cifrado-credenciales.md).

### Windows
- Usar una carpeta donde el usuario pueda escribir (por ejemplo `D:\ChuspaDB` o `C:\Users\<usuario>\ChuspaDB`). Evitar `C:\Program Files`.
- Verificar que la USB no tenga el interruptor de solo lectura activo.

### Linux
- Dar permisos al usuario sobre la carpeta:
  ```bash
  chmod -R u+rwX ChuspaDB/
  ```
- Si la USB está montada con `noexec`, no afecta: el `.jar` se ejecuta con `java -jar`, no directamente.

## 5. Despliegue paso a paso

> El nombre del `.jar` incluye la versión del `pom.xml` (aquí `0.1.0`). Ajústalo en los comandos si cambió.

### Windows (CMD o PowerShell)

1. Copiar `chuspadb-0.1.0-shaded.jar` a una carpeta con permiso de escritura, por ejemplo `D:\ChuspaDB`.
2. Crear el archivo vacío `portable.flag` en esa misma carpeta:
   - CMD: `type nul > portable.flag`
   - PowerShell: `New-Item portable.flag -ItemType File`
3. Ejecutar:
   ```bash
   java -jar chuspadb-0.1.0-shaded.jar
   ```

### Linux

1. Copiar el `.jar` a una carpeta con permiso de escritura:
   ```bash
   mkdir -p ~/ChuspaDB && cp chuspadb-0.1.0-shaded.jar ~/ChuspaDB/
   ```
2. Crear la marca:
   ```bash
   touch ~/ChuspaDB/portable.flag
   ```
3. Ejecutar:
   ```bash
   cd ~/ChuspaDB
   java -jar chuspadb-0.1.0-shaded.jar
   ```

## 6. Migrar desde una instalación estándar

La aplicación **no migra los datos automáticamente**. Al activar `portable.flag`, empieza con una carpeta vacía y ya no usa la del usuario.

1. Cerrar ChuspaDB.
2. Hacer una copia de seguridad de `~/.chuspadb/` (Windows: `C:\Users\<usuario>\.chuspadb\`).
3. Crear `portable.flag` junto al `.jar` (sección 5).
4. Crear la carpeta `.chuspadb` junto al `.jar` si no existe (`mkdir .chuspadb`).
5. Copiar `conexiones.json` desde la carpeta del usuario a `.chuspadb/` junto al `.jar`.
6. Abrir la aplicación y comprobar que las conexiones aparecen.

Para volver al modo estándar: cerrar la app, copiar `conexiones.json` de la carpeta portátil a `~/.chuspadb/` y borrar `portable.flag`.

## 7. Actualizar sin perder `conexiones.json`

Los datos están en `.chuspadb/`, separados del `.jar`, por lo que actualizar es reemplazar solo el `.jar`.

1. Cerrar ChuspaDB.
2. Copiar `.chuspadb/conexiones.json` a un lugar seguro (copia de seguridad).
3. Poner el nuevo `.jar` en la misma carpeta y retirar el anterior.
4. **No** borrar `portable.flag` ni la carpeta `.chuspadb/`.
5. Ejecutar el nuevo `.jar` (el nombre incluye la versión, por ejemplo `chuspadb-0.2.0-shaded.jar`).
6. Verificar que las conexiones siguen ahí. Si no, restaurar la copia de seguridad.

> Si se actualiza copiando una carpeta completa nueva encima, comprobar que no se sobrescriba `.chuspadb/` con una vacía.

## 8. Checklist de verificación post-despliegue

- [ ] Java está disponible: `java -version` responde sin errores.
- [ ] `portable.flag` está en la misma carpeta que el `.jar`.
- [ ] La aplicación abre con `java -jar` sin permisos de administrador.
- [ ] Tras guardar la primera conexión, existe `.chuspadb/` junto al `.jar`.
- [ ] Al guardar una conexión, aparece `conexiones.json` dentro de `.chuspadb/` junto al `.jar`.
- [ ] El `conexiones.json` de la carpeta del usuario no cambió (misma fecha de modificación).
- [ ] Al cerrar y reabrir, las conexiones siguen presentes.
- [ ] Al copiar la carpeta completa a otra ruta o equipo, la aplicación abre con las mismas conexiones.
- [ ] Se sabe dónde quedan los logs (`~/.ChuspaDB/logs/`) y que no viajan con la USB.
