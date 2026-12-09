# Capítulo 01: Instalación, primer inicio y modo portable

## Propósito y qué aprenderás

En este capítulo aprenderás a comprobar los requisitos, abrir ChuspaDB por primera vez y usar el modo portable. Los pasos se probaron en Ubuntu 24.04 sobre WSL2.

**Requisitos previos**

- Java (JDK) 25 o superior. Con JDK 17 el proyecto no compila.
- Apache Maven 3.8 o superior.
- Git y conexión a internet para la primera descarga.

## Paso a paso

### 1. Instalar y comprobar los requisitos

En Ubuntu:

```bash
sudo apt update
sudo apt install openjdk-25-jdk maven git
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
java -version
mvn -version
```

Las líneas `export` se aplican solo a la terminal abierta.

![Terminal que muestra Java 25 y Maven 3.8.7](./captura-01-versiones.png)

En la captura, las primeras líneas indican la versión de Java (25.0.5.1). Después aparece la versión de Maven (3.8.7). La línea `Java version` confirma que Maven también usa Java 25.

### 2. Descargar y ejecutar

```bash
git clone https://github.com/sis-inf/ChuspaDB.git
cd ChuspaDB
mvn clean javafx:run
```

La primera vez tarda más porque se descargan componentes.

### 3. Dónde se guardan tus datos

Al abrirse, ChuspaDB usa dos carpetas ocultas en tu directorio de usuario. En Linux son distintas porque se diferencian mayúsculas y minúsculas:

- `.chuspadb`: datos de la aplicación, como las conexiones guardadas (`conexiones.json`). En un primer inicio puede estar vacía.
- `.ChuspaDB/logs`: contiene `chuspadb.log`, el registro de actividad y errores.

Para verlas usa `ls -la ~`.

### 4. Activar el modo portable

En modo portable, la carpeta de datos `.chuspadb` se crea junto al programa. Los registros siguen guardándose en `.ChuspaDB/logs`, dentro de tu directorio de usuario. Solo funciona al ejecutar el archivo `.jar`, no con `mvn javafx:run`. Desde la carpeta `ChuspaDB`:

```bash
mvn clean package -DskipTests
mkdir -p ~/ChuspaDB-portable
cp target/chuspadb-0.1.0-shaded.jar ~/ChuspaDB-portable/
touch ~/ChuspaDB-portable/portable.flag
cd ~/ChuspaDB-portable
java -jar chuspadb-0.1.0-shaded.jar
```

Cierra la ventana y comprueba el resultado:

```bash
ls -la ~/ChuspaDB-portable
```

![Carpeta portable con el programa, portable.flag y .chuspadb](./captura-02-portable.png)

Se ven tres elementos: `chuspadb-0.1.0-shaded.jar` (el programa), `portable.flag` (archivo vacío, de tamaño 0, que activa el modo) y `.chuspadb` (la carpeta de datos).

### 5. Verificar el primer inicio

![Ventana principal de ChuspaDB sin conexiones](./captura-03-ventana-principal.png)

La ventana recién abierta muestra:

- Arriba, los menús **Archivo**, **Sesión** y **Ayuda**.
- A la izquierda, los botones **+**, **↺** y **−**, el campo **Buscar tablas o esquema** y la lista **Conexiones**.
- En el centro, los botones **Ejecutar (Ctrl+Enter)** y **Limpiar**, el texto **Sin conexión** y el área para escribir consultas.
- Debajo, el estado **Listo**, el botón **Exportar CSV...** (desactivado) y una tabla vacía con el mensaje **No columns in table**.
- A la derecha, **Estadísticas de la sesión**, con todos los valores en 0.
- En la barra inferior, **Sin conexión**.

## Ejemplos completos

### Ejemplo 1: primer inicio

**Datos de entrada:** repositorio recién descargado y JDK 25.

1. Abre una terminal en la carpeta `ChuspaDB`.
2. Ejecuta las dos líneas `export` del paso 1.
3. Ejecuta `mvn clean javafx:run`.

**Resultado:** se abre la ventana **ChuspaDB** con el estado **Sin conexión**.

### Ejemplo 2: instalación portable

**Datos de entrada:** carpeta `~/ChuspaDB-portable` y archivo `chuspadb-0.1.0-shaded.jar`.

1. Genera el programa con `mvn clean package -DskipTests`.
2. Crea la carpeta y copia el `.jar` dentro.
3. Crea `portable.flag` en la misma carpeta.
4. Ejecuta `java -jar chuspadb-0.1.0-shaded.jar` desde esa carpeta.

**Resultado:** se abre ChuspaDB y aparece `.chuspadb` dentro de `~/ChuspaDB-portable`.

## Errores frecuentes y consejos

| Problema | Solución |
|---|---|
| `module not found: javafx.controls` | Estás usando un Java antiguo. Instala JDK 25 y repite las líneas `export`. |
| El modo portable no se activa | Ejecuta el `.jar`, no `mvn javafx:run`, y deja `portable.flag` junto al `.jar`. |
| `portable.flag` no funciona | Revisa el nombre exacto: no debe llamarse `portable.flag.txt`. |
| No ves la carpeta `.chuspadb` | Está oculta. Usa `ls -la`. |
| Error en `PanelEditorSQL.fxml` y no se abre la ventana | Es un fallo conocido de la versión en desarrollo. Repórtalo o usa una versión corregida. |
| No encuentras el registro de errores en la carpeta portable | Búscalo en `~/.ChuspaDB/logs/chuspadb.log`; no se mueve con el modo portable. |

**Consejo:** el `.jar` generado en Linux está preparado para Linux. Para otro sistema, genéralo en ese sistema.

## Navegación del manual

- [Índice](../README.md)
- Capítulo anterior: [Índice](../README.md)
- Capítulo siguiente: [Interfaz principal y paneles](../02-interfaz-principal-y-paneles/README.md)
