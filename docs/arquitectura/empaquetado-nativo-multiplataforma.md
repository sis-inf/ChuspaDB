# Empaquetado nativo multiplataforma de ChuspaDB

Este documento define cómo generar instaladores nativos de ChuspaDB para Windows, Linux y macOS (x64 y arm64) usando `jlink` y `jpackage`. También cubre el manejo de las librerías nativas de JavaFX, los perfiles Maven por plataforma, las firmas y checksums y las pruebas de humo por arquitectura.

> Estado: propuesta de arquitectura. Los perfiles Maven descritos aquí **todavía no existen** en el `pom.xml`; se agregarán en un issue aparte.

## 1. Problema

JavaFX no es Java puro: cada artefacto de OpenJFX (`javafx-graphics`, `javafx-controls`, etc.) se publica con un *classifier* por sistema operativo y arquitectura (`win`, `linux`, `linux-aarch64`, `mac`, `mac-aarch64`). Esos JAR traen librerías nativas (`.dll`, `.so`, `.dylib`) para el gráfico, la fuente y el renderizado (Prism, Glass).

Consecuencias:

- El `chuspadb-<version>-shaded.jar` actual solo trae las librerías nativas de la plataforma donde se compiló. Un JAR generado en Linux **no abre** en Windows ni en macOS.
- No existe un instalador único: hay que generar un paquete por cada combinación SO + arquitectura.
- `jpackage` **no hace compilación cruzada**: un `.msi` solo se genera en Windows, un `.dmg` solo en macOS y un `.deb` solo en Linux.

## 2. Matriz de empaquetado

| Plataforma | Arquitectura | Classifier JavaFX | Formato principal | Formato alternativo | Máquina de build (CI) |
|---|---|---|---|---|---|
| Windows | x64 | `win` | `.msi` | `.exe` | `windows-latest` |
| Linux | x64 | `linux` | `.deb` | AppImage | `ubuntu-latest` |
| Linux | arm64 | `linux-aarch64` | `.deb` | AppImage | `ubuntu-24.04-arm` |
| macOS | x64 (Intel) | `mac` | `.dmg` | `.pkg` | `macos-13` |
| macOS | arm64 (Apple Silicon) | `mac-aarch64` | `.dmg` | `.pkg` | `macos-14` |

Notas:

- Windows arm64 queda **fuera de alcance** por ahora: OpenJFX no publica un classifier `win-aarch64` estable. Esos equipos pueden usar el `.msi` x64 mediante emulación.
- `.rpm` (Fedora/RHEL) se puede generar con `--type rpm` en una máquina Linux con `rpm-build`; no es parte de la matriz mínima.
- Nombre de los artefactos: `ChuspaDB-<version>-<so>-<arch>.<ext>`, por ejemplo `ChuspaDB-0.1.0-mac-aarch64.dmg`.

## 3. Requisitos de build

| Herramienta | Versión | Motivo |
|---|---|---|
| JDK (con `jlink` y `jpackage`) | 21 o superior | JavaFX 23+ requiere JDK 21 en tiempo de ejecución; el proyecto usa `javafx.version` 27.0.1 |
| Maven | 3.9+ | Build del proyecto |
| JavaFX jmods | misma versión que `javafx.version` | Necesarios para `jlink` (descarga en gluonhq.com/products/javafx, paquete "jmods" por plataforma) |
| WiX Toolset | 3.x (JDK ≤ 23) o 4/5 (JDK 24+) | Solo Windows, para `.msi`/`.exe` |
| `dpkg-deb`, `fakeroot` | del sistema | Solo Linux, para `.deb` |
| `appimagetool` | última | Solo Linux, para AppImage |
| Xcode Command Line Tools | última | Solo macOS, para `.dmg` y firma |

> El `pom.xml` compila con `<release>17</release>`. Eso es válido, pero el runtime empaquetado debe ser JDK 21+ por JavaFX.

## 4. Manejo de los módulos nativos de JavaFX

ChuspaDB es modular (`src/main/java/module-info.java`, módulo `edu.sisinf.chuspadb`) y usa `javafx.controls` y `javafx.fxml`.

### 4.1 Regla principal

Para `jlink` se usan los **jmods** de JavaFX de la plataforma destino, no los JAR de Maven Central. Los jmods ya incluyen las librerías nativas en el lugar correcto, y `jlink` las copia a `runtime/bin` (Windows) o `runtime/lib` (Linux/macOS).

### 4.2 Dependencias no modulares

Algunas dependencias (POI, RichTextFX y sus dependencias, drivers JDBC) son módulos automáticos o no tienen `module-info`. `jlink` **no acepta módulos automáticos**. Por eso se usa una estrategia en dos pasos:

1. `jlink` construye un **runtime mínimo** solo con módulos del JDK y de JavaFX.
2. `jpackage` empaqueta ese runtime junto con los JAR de la app y sus dependencias (`--input`), y arranca la app con el classpath/module-path.

### 4.3 Módulos del runtime

Lista inicial (se valida con `jdeps`, ver 4.4):

```text
java.base,java.desktop,java.logging,java.naming,java.net.http,java.scripting,
java.sql,java.xml,java.management,jdk.crypto.ec,jdk.unsupported,jdk.zipfs,
javafx.base,javafx.graphics,javafx.controls,javafx.fxml
```

- `jdk.crypto.ec`: conexiones TLS a MySQL/PostgreSQL.
- `java.naming` y `java.management`: los usan los drivers JDBC y Logback.
- `jdk.unsupported`: lo usan algunas dependencias (por ejemplo POI).

### 4.4 Calcular los módulos con `jdeps`

```bash
mvn -q clean package -DskipTests
mvn -q dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/libs
jdeps --multi-release 21 --ignore-missing-deps --print-module-deps \
      --class-path "target/libs/*" target/chuspadb-0.1.0.jar
```

La salida es la lista para `--add-modules`. Se suman los de JavaFX.

## 5. Comandos de ejemplo

Variables usadas (ajustar por plataforma):

```bash
VERSION=0.1.0
FX_JMODS=/ruta/javafx-jmods-27.0.1     # jmods de la plataforma destino
MAIN_CLASS=edu.sisinf.chuspadb.Launcher  # la definida en el pom.xml
```

### 5.1 Runtime con `jlink` (igual en las 3 plataformas)

```bash
jlink \
  --module-path "$FX_JMODS" \
  --add-modules java.base,java.desktop,java.logging,java.naming,java.net.http,java.scripting,java.sql,java.xml,java.management,jdk.crypto.ec,jdk.unsupported,jdk.zipfs,javafx.base,javafx.graphics,javafx.controls,javafx.fxml \
  --strip-debug --no-header-files --no-man-pages --compress=zip-6 \
  --output target/runtime
```

Preparar la carpeta de entrada (sin los JAR de JavaFX de Maven, que ya van en el runtime):

```bash
mkdir -p target/input
cp target/chuspadb-$VERSION.jar target/input/
cp target/libs/*.jar target/input/
rm -f target/input/javafx-*.jar
```

### 5.2 Windows x64 (`.msi` / `.exe`)

```powershell
jpackage --type msi `
  --name ChuspaDB --app-version $env:VERSION --vendor "sis-inf" `
  --input target\input --main-jar chuspadb-$env:VERSION.jar --main-class $env:MAIN_CLASS `
  --runtime-image target\runtime `
  --icon src\packaging\windows\chuspadb.ico `
  --win-menu --win-shortcut --win-dir-chooser `
  --win-upgrade-uuid 6f1c2d4e-0000-4000-8000-c4a5bad00001 `
  --dest target\dist
```

Para `.exe` cambiar `--type exe`. El `--win-upgrade-uuid` debe ser fijo entre versiones para que el instalador actualice en vez de duplicar.

### 5.3 Linux x64 / arm64 (`.deb` / AppImage)

```bash
jpackage --type deb \
  --name chuspadb --app-version "$VERSION" --vendor "sis-inf" \
  --input target/input --main-jar chuspadb-$VERSION.jar --main-class "$MAIN_CLASS" \
  --runtime-image target/runtime \
  --icon src/packaging/linux/chuspadb.png \
  --linux-shortcut --linux-menu-group "Development" \
  --linux-deb-maintainer "equipo@sisinf.edu" \
  --dest target/dist
```

AppImage (a partir de una imagen de app):

```bash
jpackage --type app-image --name ChuspaDB \
  --input target/input --main-jar chuspadb-$VERSION.jar --main-class "$MAIN_CLASS" \
  --runtime-image target/runtime --dest target/appimage
# Crear ChuspaDB.AppDir con AppRun, chuspadb.desktop y chuspadb.png apuntando a ChuspaDB/bin/ChuspaDB
ARCH=x86_64 appimagetool target/appimage/ChuspaDB.AppDir target/dist/ChuspaDB-$VERSION-linux-x64.AppImage
```

En arm64 usar `ARCH=aarch64` y los jmods `linux-aarch64`.

### 5.4 macOS Intel y Apple Silicon (`.dmg`)

Se ejecuta **dos veces**, una en cada tipo de máquina, con los jmods `mac` (Intel) o `mac-aarch64` (Apple Silicon):

```bash
jpackage --type dmg \
  --name ChuspaDB --app-version "$VERSION" --vendor "sis-inf" \
  --input target/input --main-jar chuspadb-$VERSION.jar --main-class "$MAIN_CLASS" \
  --runtime-image target/runtime \
  --icon src/packaging/macos/chuspadb.icns \
  --mac-package-identifier edu.sisinf.chuspadb \
  --mac-sign --mac-signing-key-user-name "Developer ID Application: <Nombre> (<TEAMID>)" \
  --dest target/dist
```

No se genera un binario universal: el runtime de Java y las librerías de JavaFX son por arquitectura. Se publican dos `.dmg`.

## 6. Perfiles Maven por plataforma (propuesta)

Cada perfil fija el classifier de JavaFX y el tipo de paquete. Se activan solos según el SO, o a mano con `-P`.

```xml
<profiles>
  <profile>
    <id>win-x64</id>
    <activation><os><family>windows</family><arch>amd64</arch></os></activation>
    <properties>
      <javafx.platform>win</javafx.platform>
      <jpackage.type>msi</jpackage.type>
    </properties>
  </profile>
  <profile>
    <id>linux-x64</id>
    <activation><os><family>unix</family><name>Linux</name><arch>amd64</arch></os></activation>
    <properties>
      <javafx.platform>linux</javafx.platform>
      <jpackage.type>deb</jpackage.type>
    </properties>
  </profile>
  <profile>
    <id>linux-aarch64</id>
    <activation><os><family>unix</family><name>Linux</name><arch>aarch64</arch></os></activation>
    <properties>
      <javafx.platform>linux-aarch64</javafx.platform>
      <jpackage.type>deb</jpackage.type>
    </properties>
  </profile>
  <profile>
    <id>mac-x64</id>
    <activation><os><family>mac</family><arch>x86_64</arch></os></activation>
    <properties>
      <javafx.platform>mac</javafx.platform>
      <jpackage.type>dmg</jpackage.type>
    </properties>
  </profile>
  <profile>
    <id>mac-aarch64</id>
    <activation><os><family>mac</family><arch>aarch64</arch></os></activation>
    <properties>
      <javafx.platform>mac-aarch64</javafx.platform>
      <jpackage.type>dmg</jpackage.type>
    </properties>
  </profile>
</profiles>
```

Las dependencias de JavaFX usarían `<classifier>${javafx.platform}</classifier>`. Los pasos de `jlink` y `jpackage` se pueden ejecutar con `exec-maven-plugin` o con `org.panteleyev:jpackage-maven-plugin`, leyendo `${jpackage.type}`.

Uso:

```bash
mvn clean package -Pmac-aarch64 -DskipTests
```

## 7. Firmas y checksums

| Plataforma | Firma | Herramienta | Verificación |
|---|---|---|---|
| Windows | Certificado Authenticode (OV/EV) | `signtool sign /fd sha256 /tr <tsa> /td sha256 ChuspaDB.msi` | `signtool verify /pa ChuspaDB.msi` |
| Linux `.deb` | Firma GPG del paquete o del repositorio | `dpkg-sig --sign builder` o `debsigs` | `dpkg-sig --verify` |
| Linux AppImage | Firma GPG embebida | `appimagetool --sign` | `./ChuspaDB.AppImage --appimage-signature` |
| macOS | Developer ID + notarización | `--mac-sign` y luego `xcrun notarytool submit ... --wait` y `xcrun stapler staple ChuspaDB.dmg` | `spctl -a -vv -t install ChuspaDB.dmg` |

Checksums (para todos los artefactos):

```bash
cd target/dist
sha256sum ChuspaDB-* > SHA256SUMS.txt          # Linux
shasum -a 256 ChuspaDB-* > SHA256SUMS.txt      # macOS
Get-FileHash ChuspaDB-* -Algorithm SHA256       # Windows (PowerShell)
gpg --armor --detach-sign SHA256SUMS.txt        # firma del archivo de checksums
```

Verificación del usuario: `sha256sum -c SHA256SUMS.txt` y `gpg --verify SHA256SUMS.txt.asc SHA256SUMS.txt`.

Los certificados y claves se guardan como *secrets* del CI, nunca en el repositorio.

## 8. Integración en CI (propuesta)

Un workflow con matriz, un job por fila de la tabla de la sección 2:

```yaml
strategy:
  matrix:
    include:
      - { os: windows-latest,   profile: win-x64 }
      - { os: ubuntu-latest,    profile: linux-x64 }
      - { os: ubuntu-24.04-arm, profile: linux-aarch64 }
      - { os: macos-13,         profile: mac-x64 }
      - { os: macos-14,         profile: mac-aarch64 }
runs-on: ${{ matrix.os }}
steps:
  - uses: actions/checkout@v4
  - uses: actions/setup-java@v4
    with: { distribution: temurin, java-version: '21' }
  - run: mvn -B clean package -P${{ matrix.profile }}
  - uses: actions/upload-artifact@v4
    with: { name: chuspadb-${{ matrix.profile }}, path: target/dist/* }
```

Un job final junta los artefactos, genera `SHA256SUMS.txt`, lo firma y publica el *release*.

## 9. Pruebas de humo por arquitectura

Se ejecutan sobre el paquete **instalado**, en una máquina limpia (sin JDK instalado) de cada arquitectura.

| # | Prueba | Resultado esperado |
|---|---|---|
| 1 | Instalar el paquete | Instala sin errores ni pedir Java |
| 2 | Abrir ChuspaDB desde el menú / acceso directo | La ventana principal aparece en menos de 10 s |
| 3 | Revisar la arquitectura del runtime | `release` del runtime indica la arquitectura correcta (`OS_ARCH`) |
| 4 | Crear conexión SQLite nueva | Se crea el archivo `.db` y se conecta |
| 5 | Ejecutar `SELECT 1` en el editor SQL | Muestra el resultado en la tabla |
| 6 | Conexión a MySQL/PostgreSQL con TLS (si hay servidor de prueba) | Conecta sin error de cifrado |
| 7 | Exportar un resultado a CSV, JSON y Excel | Se generan los tres archivos y abren |
| 8 | Cerrar y abrir de nuevo | Las conexiones guardadas siguen ahí (`~/.chuspadb/conexiones.json`) |
| 9 | Revisar logs | Sin `UnsatisfiedLinkError` ni `Module ... not found` |
| 10 | Desinstalar | Se elimina la app; los datos del usuario en `~/.chuspadb` se conservan |

Comprobar la arquitectura del runtime instalado:

```bash
# Linux
grep OS_ARCH /opt/chuspadb/lib/runtime/release
# macOS
grep OS_ARCH /Applications/ChuspaDB.app/Contents/runtime/Contents/Home/release
lipo -archs /Applications/ChuspaDB.app/Contents/MacOS/ChuspaDB
```

```powershell
# Windows
Select-String OS_ARCH "C:\Program Files\ChuspaDB\runtime\release"
```

## 10. Checklist de validación por plataforma

### Windows x64
- [ ] `.msi` y `.exe` generados con jmods `win`.
- [ ] Firmados con Authenticode; `signtool verify` sin errores.
- [ ] SmartScreen no bloquea la instalación (o muestra el editor firmado).
- [ ] Acceso directo en el menú Inicio y en el escritorio.
- [ ] Actualizar desde la versión anterior no duplica la instalación (`--win-upgrade-uuid`).
- [ ] Pruebas de humo 1–10 superadas.

### Linux x64 y arm64
- [ ] `.deb` y AppImage generados con jmods `linux` / `linux-aarch64`.
- [ ] `sudo apt install ./chuspadb_<version>_amd64.deb` (o `_arm64`) sin dependencias faltantes.
- [ ] Entrada en el menú de aplicaciones con icono.
- [ ] AppImage abre con `chmod +x` y doble clic, sin instalar.
- [ ] Firma GPG verificada.
- [ ] Pruebas de humo 1–10 superadas en ambas arquitecturas.

### macOS Intel (x64) y Apple Silicon (arm64)
- [ ] Un `.dmg` por arquitectura, con jmods `mac` / `mac-aarch64`.
- [ ] `lipo -archs` muestra `x86_64` o `arm64` según corresponda.
- [ ] Firmado con Developer ID, notarizado y con *staple*.
- [ ] `spctl -a -vv` muestra "accepted"; Gatekeeper no bloquea la app.
- [ ] La versión arm64 corre de forma nativa (sin Rosetta).
- [ ] Pruebas de humo 1–10 superadas en ambas arquitecturas.

### Todas las plataformas
- [ ] `SHA256SUMS.txt` generado, firmado y publicado junto a los artefactos.
- [ ] La versión mostrada en la app coincide con `--app-version`.
- [ ] Nombres de artefactos siguen `ChuspaDB-<version>-<so>-<arch>.<ext>`.

## 11. Riesgos y decisiones

| Riesgo | Mitigación |
|---|---|
| Mezclar JAR de JavaFX de otra plataforma | Quitar `javafx-*.jar` de `--input`; JavaFX va solo en el runtime vía jmods |
| `jlink` falla por módulos automáticos | Runtime solo con JDK + JavaFX; dependencias por `--input` |
| Falta un módulo del JDK en tiempo de ejecución | Recalcular con `jdeps` en cada cambio de dependencias; prueba de humo 9 |
| Certificados vencidos | Usar *timestamp* (TSA) al firmar y revisar fechas antes de cada release |
| Sin máquinas arm64 en CI | Runners `ubuntu-24.04-arm` y `macos-14`; si no hay, validar a mano antes del release |

## 12. Referencias

- `jpackage`: https://docs.oracle.com/en/java/javase/21/docs/specs/man/jpackage.html
- `jlink`: https://docs.oracle.com/en/java/javase/21/docs/specs/man/jlink.html
- OpenJFX, aplicaciones modulares e imágenes de runtime: https://openjfx.io/openjfx-docs/
- Notarización de Apple: https://developer.apple.com/documentation/security/notarizing_macos_software_before_distribution
- Documentos relacionados: `docs/despliegue.md`, `docs/guia-despliegue-portable.md`, `docs/integracion-ci.md`
