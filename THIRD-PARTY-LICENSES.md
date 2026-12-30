# Licencias de terceros de ChuspaDB

ChuspaDB se publica bajo la [licencia MIT](LICENSE) (© 2026 SIS-INF). Este documento audita las licencias de todas las dependencias que declara `pom.xml`, incluidas las transitivas, y resume qué obligaciones hay al distribuir la aplicación como fat JAR (`maven-shade-plugin`) o como paquete nativo con `jpackage`.

> Este documento es una auditoría técnica del equipo, no asesoría legal. Ante una distribución comercial o dudas de interpretación, consultar a una persona con formación jurídica.

## 1. Método

- Fuente: `pom.xml` de `dev` (commit `3ebcf8a`), versión del proyecto `0.1.0`.
- Árbol resuelto con `mvn dependency:list` (incluye transitivas, clasificador `win` de JavaFX).
- Licencia tomada del bloque `<licenses>` del POM publicado en Maven Central de cada artefacto (o de su POM padre cuando el artefacto no la declara) y contrastada con la licencia oficial del proyecto.
- Para regenerar el inventario:

```bash
mvn -B dependency:list -DoutputFile=target/dependencias.txt
mvn -B org.codehaus.mojo:license-maven-plugin:2.4.0:aggregate-third-party-report
# Reporte: target/site/aggregate-third-party-report.html
```

## 2. Resumen

| Licencia | Dependencias que se distribuyen | ¿Compatible con distribuir ChuspaDB bajo MIT? |
| --- | --- | --- |
| Apache-2.0 | Jackson, Apache POI y sus dependencias, SQLite JDBC, Log4j API | Sí. Exige conservar la licencia y los archivos `NOTICE`. |
| BSD-2-Clause / BSD-3-Clause | PostgreSQL JDBC, RichTextFX y sus módulos, Protobuf, curvesapi | Sí. Exige conservar el aviso de copyright y la licencia. |
| MIT | SLF4J API, Checker Qual | Sí. Exige conservar el aviso de copyright y la licencia. |
| EPL-2.0 / LGPL-2.1 (doble licencia) | Logback | Sí, eligiendo EPL-2.0 y sin modificar Logback. |
| GPLv2 + Classpath Exception | JavaFX (OpenJFX); también el JRE que incluye `jpackage` | Sí, gracias a la Classpath Exception. Exige entregar la licencia y ofrecer el código fuente de OpenJFX/OpenJDK. |
| GPLv2 + Universal FOSS Exception | MySQL Connector/J | Sí para distribuir ChuspaDB como software libre MIT. Es la dependencia que más condiciones impone (ver §4.1). |
| EPL-2.0, MIT, Apache-2.0 (solo `test`) | JUnit, Mockito, Byte Buddy, etc. | No se distribuyen: no generan obligaciones en los binarios. |

**Conclusión:** ninguna dependencia impide distribuir ChuspaDB bajo MIT. Las obligaciones son de **atribución** (incluir licencias y avisos) y, para JavaFX, el JRE y MySQL Connector/J, de **ofrecer el código fuente** de esos componentes. El código fuente de ChuspaDB sigue siendo MIT.

## 3. Inventario completo

### 3.1. Dependencias directas de ejecución

| Dependencia (`groupId:artifactId`) | Versión | Scope | Licencia (SPDX) | Licencia oficial |
| --- | --- | --- | --- | --- |
| `org.openjfx:javafx-controls` | 27.0.1 | compile | GPL-2.0-only WITH Classpath-exception-2.0 | [openjdk.org/legal/gplv2+ce.html](https://openjdk.org/legal/gplv2+ce.html) |
| `org.openjfx:javafx-fxml` | 27.0.1 | compile | GPL-2.0-only WITH Classpath-exception-2.0 | [openjdk.org/legal/gplv2+ce.html](https://openjdk.org/legal/gplv2+ce.html) |
| `org.xerial:sqlite-jdbc` | 3.46.0.0 | compile | Apache-2.0 (el motor SQLite embebido es de dominio público) | [apache.org/licenses/LICENSE-2.0](https://www.apache.org/licenses/LICENSE-2.0) · [sqlite.org/copyright.html](https://www.sqlite.org/copyright.html) |
| `com.mysql:mysql-connector-j` | 26.10.0 | compile | GPL-2.0-only WITH Universal-FOSS-exception-1.0 | [oss.oracle.com/licenses/universal-foss-exception](https://oss.oracle.com/licenses/universal-foss-exception/) · [GPLv2](https://www.gnu.org/licenses/old-licenses/gpl-2.0.html) |
| `org.postgresql:postgresql` | 42.7.0 | compile | BSD-2-Clause | [jdbc.postgresql.org/license](https://jdbc.postgresql.org/license/) |
| `org.fxmisc.richtext:richtextfx` | 0.11.7 | compile | BSD-2-Clause **o** GPL-2.0 WITH Classpath-exception-2.0 (a elección) | [opensource.org/license/bsd-2-clause](https://opensource.org/license/bsd-2-clause) |
| `com.fasterxml.jackson.core:jackson-databind` | 2.22.2 | compile | Apache-2.0 | [apache.org/licenses/LICENSE-2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| `org.apache.poi:poi-ooxml` | 5.2.5 | compile | Apache-2.0 | [apache.org/licenses/LICENSE-2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| `org.slf4j:slf4j-api` | 2.0.20 | compile | MIT | [slf4j.org/license.html](https://www.slf4j.org/license.html) |
| `ch.qos.logback:logback-classic` | 1.6.7 | runtime | EPL-2.0 **o** LGPL-2.1-only (a elección) | [logback.qos.ch/license.html](https://logback.qos.ch/license.html) |

### 3.2. Dependencias transitivas que también se distribuyen

| Dependencia | Versión | Llega por | Licencia (SPDX) |
| --- | --- | --- | --- |
| `org.openjfx:javafx-base` | 27.0.1 | JavaFX | GPL-2.0-only WITH Classpath-exception-2.0 |
| `org.openjfx:javafx-graphics` | 27.0.1 | JavaFX | GPL-2.0-only WITH Classpath-exception-2.0 |
| `com.google.protobuf:protobuf-java` | 4.36.1 | MySQL Connector/J | BSD-3-Clause |
| `com.fasterxml.jackson.core:jackson-core` | 2.22.2 | Jackson | Apache-2.0 |
| `com.fasterxml.jackson.core:jackson-annotations` | 2.22 | Jackson | Apache-2.0 |
| `org.apache.poi:poi` | 5.2.5 | Apache POI | Apache-2.0 |
| `org.apache.poi:poi-ooxml-lite` | 5.2.5 | Apache POI | Apache-2.0 |
| `org.apache.xmlbeans:xmlbeans` | 5.2.0 | Apache POI | Apache-2.0 |
| `org.apache.commons:commons-compress` | 1.25.0 | Apache POI | Apache-2.0 |
| `org.apache.commons:commons-collections4` | 4.4 | Apache POI | Apache-2.0 |
| `org.apache.commons:commons-math3` | 3.6.1 | Apache POI | Apache-2.0 |
| `commons-io:commons-io` | 2.15.0 | Apache POI | Apache-2.0 |
| `commons-codec:commons-codec` | 1.16.0 | Apache POI | Apache-2.0 |
| `org.apache.logging.log4j:log4j-api` | 2.21.1 | Apache POI | Apache-2.0 |
| `com.zaxxer:SparseBitSet` | 1.3 | Apache POI | Apache-2.0 |
| `com.github.virtuald:curvesapi` | 1.08 | Apache POI | BSD-3-Clause |
| `org.fxmisc.flowless:flowless` | 0.7.4 | RichTextFX | BSD-2-Clause |
| `org.fxmisc.undo:undofx` | 2.1.1 | RichTextFX | BSD-2-Clause |
| `org.fxmisc.wellbehaved:wellbehavedfx` | 0.3.3 | RichTextFX | BSD-2-Clause |
| `org.reactfx:reactfx` | 2.0-M5 | RichTextFX | BSD-2-Clause |
| `ch.qos.logback:logback-core` | 1.6.7 | Logback | EPL-2.0 o LGPL-2.1-only |
| `org.checkerframework:checker-qual` | 3.31.0 | PostgreSQL JDBC | MIT |

### 3.3. Dependencias de prueba (no se distribuyen)

| Dependencia | Versión | Licencia (SPDX) |
| --- | --- | --- |
| `org.junit.jupiter:junit-jupiter` (+ `-api`, `-engine`, `-params`) | 6.1.3 | EPL-2.0 |
| `org.junit.platform:junit-platform-commons` / `-engine` | 6.1.3 | EPL-2.0 |
| `org.opentest4j:opentest4j` | 1.3.0 | Apache-2.0 |
| `org.apiguardian:apiguardian-api` | 1.1.2 | Apache-2.0 |
| `org.jspecify:jspecify` | 1.0.0 | Apache-2.0 |
| `org.mockito:mockito-core` / `mockito-junit-jupiter` | 5.24.0 | MIT |
| `net.bytebuddy:byte-buddy` / `byte-buddy-agent` | 1.17.7 | Apache-2.0 |
| `org.objenesis:objenesis` | 3.3 | Apache-2.0 |

### 3.4. Plugins de compilación (no se distribuyen)

`maven-compiler-plugin`, `maven-surefire-plugin`, `maven-shade-plugin` y `maven-checkstyle-plugin` (Apache-2.0), `javafx-maven-plugin` (Apache-2.0), `jacoco-maven-plugin` (EPL-2.0) y `com.puppycrawl.tools:checkstyle` 10.26.1 (LGPL-2.1-or-later). Se ejecutan solo al compilar y no se copian al JAR, así que no generan obligaciones de distribución.

## 4. Análisis de las licencias que requieren atención

### 4.1. MySQL Connector/J: GPLv2 + Universal FOSS Exception

- **Licencia base:** GPLv2. Por sí sola, distribuir un programa que enlaza Connector/J obligaría a licenciar el conjunto bajo GPLv2, algo incompatible con publicar ChuspaDB solo bajo MIT.
- **Excepción:** la *Universal FOSS Exception 1.0* de Oracle permite combinar y distribuir Connector/J con software bajo cualquier licencia aprobada por la OSI o la FSF (MIT lo está), **sin** que ese software pase a ser GPL, siempre que:
  1. Connector/J se distribuya **sin modificar**.
  2. Se mantenga para Connector/J su licencia GPLv2 + excepción (no se relicencia como MIT).
  3. Se cumplan las obligaciones de la GPLv2 **respecto a Connector/J**: incluir su licencia y ofrecer su código fuente.
- **Riesgo:** la excepción cubre la distribución de software libre. Si alguien redistribuye ChuspaDB dentro de un producto **cerrado** (no OSI/FSF), la excepción deja de cubrirlo y necesitaría una licencia comercial de Oracle o quitar el driver. El fat JAR lo incluye; quien lo redistribuya debe saberlo.
- **Mitigación posible (no obligatoria):** marcar `mysql-connector-j` como `provided`/opcional y pedir al usuario que coloque el JAR, para que el binario oficial no lo incluya. Hoy `module-info.java` declara `requires mysql.connector.j;`, así que este cambio exigiría también `requires static` y carga dinámica del driver.

### 4.2. JavaFX (OpenJFX): GPLv2 + Classpath Exception

- **Licencia base:** GPLv2.
- **Excepción:** la *Classpath Exception* permite enlazar JavaFX con módulos independientes y distribuir el resultado bajo la licencia que se elija para esos módulos. Por eso ChuspaDB puede ser MIT aunque use `javafx-controls` y `javafx-fxml`.
- **Condiciones:**
  1. JavaFX no se modifica (si se modificara, esa parte modificada sería GPLv2).
  2. Los JAR de JavaFX conservan su licencia GPLv2+CE y se incluye ese texto.
  3. Como es GPLv2, al distribuir binarios de JavaFX hay que **ofrecer su código fuente**. Basta con enlazar la etiqueta exacta del repositorio oficial ([github.com/openjdk/jfx](https://github.com/openjdk/jfx), etiqueta `27.0.1`), dado que no se modifica.
- **Nota técnica:** los JAR de JavaFX 27.0.1 están compilados para Java 25 (versión de clase 69). Esto no cambia la licencia, pero sí el JRE que empaqueta `jpackage` (§5.2).

### 4.3. Logback: EPL-2.0 o LGPL-2.1

Doble licencia a elección del distribuidor. Se recomienda **EPL-2.0**: permite distribuir Logback sin modificar junto con código MIT, exigiendo incluir la licencia y ofrecer su código fuente (repositorio oficial [github.com/qos-ch/logback](https://github.com/qos-ch/logback)). La opción LGPL-2.1 obligaría además a permitir que el usuario reemplace la librería, algo incómodo dentro de un fat JAR.

### 4.4. RichTextFX: BSD-2-Clause o GPLv2+CE

Doble licencia. Se elige **BSD-2-Clause**, que solo exige conservar el aviso de copyright y la licencia.

### 4.5. Apache-2.0 (Jackson, POI, Commons, SQLite JDBC, Log4j API)

Compatible con MIT. Obligaciones al distribuir:

- Incluir el texto de la Apache License 2.0.
- Incluir el contenido de los archivos `META-INF/NOTICE` de cada JAR. **Atención:** la configuración actual de `maven-shade-plugin` en `pom.xml` solo usa `ManifestResourceTransformer` y `ServicesResourceTransformer`; al fusionar los JAR, los `META-INF/NOTICE` y `META-INF/LICENSE` de varias librerías se pisan entre sí y solo sobrevive uno. Ver §6.

### 4.6. BSD y MIT

PostgreSQL JDBC, Protobuf, curvesapi, RichTextFX y sus módulos, SLF4J y Checker Qual: solo exigen reproducir el aviso de copyright y el texto de la licencia en la distribución binaria.

## 5. Obligaciones según el formato de distribución

### 5.1. Fat JAR (`chuspadb-0.1.0-shaded.jar`)

| Obligación | Cómo cumplirla |
| --- | --- |
| Textos de licencia de cada dependencia | Incluir este archivo y una carpeta `licenses/` con los textos de Apache-2.0, BSD-2-Clause, BSD-3-Clause, MIT, EPL-2.0, GPLv2, Classpath Exception y Universal FOSS Exception. |
| `NOTICE` de Apache | Fusionarlos en el JAR con `ApacheNoticeResourceTransformer` (ver §6) y copiarlos también al paquete de la release. |
| Código fuente de JavaFX, MySQL Connector/J y Logback | Enlazar en la release y en este archivo la etiqueta exacta de cada repositorio oficial. Como no se modifican, alcanza con el enlace al código publicado por el proyecto. |
| No modificar componentes GPL | No aplicar `minimizeJar` ni *relocation* sobre `com.mysql`, `javafx` ni `ch.qos.logback`: son transformaciones del binario y podrían considerarse modificación. |

### 5.2. Paquete nativo con `jpackage`

Además de todo lo de §5.1:

| Obligación | Cómo cumplirla |
| --- | --- |
| JRE incluido (OpenJDK, GPLv2+CE) | `jpackage` copia un runtime de Java (Java 25 o superior, por JavaFX 27.0.1). Su carpeta `legal/` debe conservarse completa; no borrarla para reducir tamaño. |
| Código fuente del JRE | Indicar la distribución usada (por ejemplo Eclipse Temurin 25) y enlazar su código fuente. |
| Licencias visibles para el usuario | Copiar `THIRD-PARTY-LICENSES.md` y `licenses/` dentro del instalador (`--app-content`) y, si el instalador muestra una licencia (`--license-file`), usar `LICENSE` de ChuspaDB y mencionar este archivo. |

## 6. Recomendaciones

1. **Fusionar `NOTICE` y licencias en el fat JAR.** Agregar a la configuración de `maven-shade-plugin`:

   ```xml
   <transformer implementation="org.apache.maven.plugins.shade.resource.ApacheLicenseResourceTransformer"/>
   <transformer implementation="org.apache.maven.plugins.shade.resource.ApacheNoticeResourceTransformer">
       <addHeader>false</addHeader>
   </transformer>
   ```

   y excluir las firmas (`META-INF/*.SF`, `*.DSA`, `*.RSA`) para que el JAR sombreado no quede inválido.
2. **Generar el inventario en CI.** Ejecutar `license-maven-plugin` (`aggregate-third-party-report`) en el pipeline y fallar si aparece una licencia fuera de la lista permitida: Apache-2.0, BSD-2-Clause, BSD-3-Clause, MIT, EPL-2.0, LGPL-2.1, GPL-2.0 WITH Classpath-exception-2.0 y GPL-2.0 WITH Universal-FOSS-exception-1.0.
3. **Revisar este archivo al cambiar `pom.xml`.** Cada PR que agregue o actualice una dependencia debe actualizar la tabla correspondiente de §3.
4. **Avisar en el README de la release** que el binario incluye MySQL Connector/J bajo GPLv2 + Universal FOSS Exception, para quien quiera reempaquetar ChuspaDB en software no libre.
5. **Corregir `docs/dependencias.md`**, que aún lista versiones anteriores (JavaFX 21.0.2, Connector/J 8.3.0, Jackson 2.16.1) y `slf4j-simple`, que ya no está en `pom.xml` (hoy se usa Logback). Queda para un issue aparte porque este issue solo permite tocar `THIRD-PARTY-LICENSES.md`.

## 7. Textos de licencia oficiales

| Licencia | Enlace oficial |
| --- | --- |
| Apache License 2.0 | <https://www.apache.org/licenses/LICENSE-2.0> |
| BSD 2-Clause | <https://opensource.org/license/bsd-2-clause> |
| BSD 3-Clause | <https://opensource.org/license/bsd-3-clause> |
| MIT | <https://opensource.org/license/mit> |
| Eclipse Public License 2.0 | <https://www.eclipse.org/legal/epl-2.0/> |
| GNU LGPL 2.1 | <https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html> |
| GNU GPL 2.0 | <https://www.gnu.org/licenses/old-licenses/gpl-2.0.html> |
| GPLv2 + Classpath Exception (OpenJDK/OpenJFX) | <https://openjdk.org/legal/gplv2+ce.html> |
| Universal FOSS Exception 1.0 (Oracle) | <https://oss.oracle.com/licenses/universal-foss-exception/> |
| SQLite (dominio público) | <https://www.sqlite.org/copyright.html> |

Código fuente de los componentes con obligación de ofrecerlo:

| Componente | Repositorio oficial |
| --- | --- |
| OpenJFX 27.0.1 | <https://github.com/openjdk/jfx> |
| MySQL Connector/J 26.10.0 | <https://github.com/mysql/mysql-connector-j> |
| Logback 1.6.7 | <https://github.com/qos-ch/logback> |
| OpenJDK (runtime de `jpackage`) | <https://github.com/openjdk/jdk> |
