# Gobernanza de ChuspaDB

## 1. Propósito y alcance

Este documento define los roles del proyecto, el proceso de revisión de contribuciones, los criterios para aceptar nuevos motores de base de datos y exportadores, el flujo de `dev` a `main` y la política de versionado.

Complementa [CONTRIBUTING.md](CONTRIBUTING.md), que describe el flujo de trabajo con forks, ramas, commits y pull requests, y el archivo [.github/CODEOWNERS](.github/CODEOWNERS), que indica quién revisa cada parte del repositorio.

## 2. Roles

### Colaboradores

- Comentan en un issue que quieren trabajarlo y esperan confirmación antes de empezar.
- Trabajan en su fork, en una rama creada desde `dev` con el formato `tipo/descripcion`.
- Mantienen cada pull request enfocado en un solo issue: un issue, una rama, un PR.
- Referencian el issue con `Closes #N` y atienden las observaciones de la revisión.

### Revisores

- Revisan que el pull request apunte a `dev`, referencie su issue y no incluya cambios ajenos a él.
- Comprueban que el CI haya pasado.
- Aprueban el pull request o piden cambios concretos.

### Mantenedores

- Confirman quién trabaja en cada issue.
- Integran los pull requests aprobados en `dev` y llevan `dev` a `main` (sección 5).
- Deciden la incorporación de nuevos motores y exportadores (sección 4).

Los responsables de revisión están definidos en [.github/CODEOWNERS](.github/CODEOWNERS). Hoy, `@erwinsaul` es el responsable de todo el repositorio y de la carpeta `docs/`.

## 3. Proceso de revisión

1. El colaborador abre el pull request contra `dev` con la plantilla del repositorio y la línea `Closes #N`.
2. El CI valida la descripción del PR, la estructura del proyecto, la compilación, las pruebas y el checkstyle. Si el PR modifica `src/main/java/`, también exige una entrada en `CHANGELOG.md`.
3. Todo pull request necesita al menos una revisión aprobada y el CI en verde antes de integrarse.
4. Nadie hace push directo a `main` ni a `dev`.

## 4. Criterios de soporte para motores de base de datos y exportadores

ChuspaDB soporta hoy tres motores (`SQLite`, `MySQL` y `PostgreSQL`, definidos en `TipoMotor`) y tres exportadores (`ExportadorCSV`, `ExportadorJSON` y `ExportadorExcel`).

### Nuevo motor de base de datos

Un motor nuevo se acepta cuando:

- Hay un issue que lo propone, confirmado por un mantenedor.
- Su driver JDBC está agregado a `pom.xml`.
- Sigue los pasos de la sección «Agregar soporte para un nuevo motor de base de datos» de [CONTRIBUTING.md](CONTRIBUTING.md) y de [docs/guia-nuevo-motor-bd.md](docs/guia-nuevo-motor-bd.md): constante en `TipoMotor`, clase de conexión que implementa `IConexionDAO`, registro en el mapa de DAOs de `App.java` y opción en el diálogo de nueva conexión.
- Incluye pruebas unitarias de la nueva clase de conexión y de su registro, y el CI pasa.

### Nuevo exportador

Un exportador nuevo se acepta cuando:

- Hay un issue que lo propone, confirmado por un mantenedor.
- Usa la misma interfaz que los exportadores existentes y cumple el contrato de [docs/guia-nuevo-exportador.md](docs/guia-nuevo-exportador.md): escribe todos los registros, mantiene el formato esperado e informa los errores.
- El CI pasa.

## 5. Flujo de `dev` a `main`

- `dev` es la rama de desarrollo y el destino de todos los pull requests.
- `main` contiene la versión estable y solo recibe merges desde `dev`.
- Solo un mantenedor lleva `dev` a `main`, mediante un merge.

## 6. Versionado

ChuspaDB usa [versionado semántico](https://semver.org/lang/es/) (`MAYOR.MENOR.PARCHE`), como indica `CHANGELOG.md`. La versión actual está en `pom.xml`.

- **MAYOR:** cambios incompatibles con versiones anteriores.
- **MENOR:** funcionalidades nuevas compatibles, por ejemplo un motor o un exportador nuevo.
- **PARCHE:** correcciones de errores compatibles.

Mientras la versión mayor sea `0`, el proyecto está en desarrollo inicial y puede tener cambios incompatibles entre versiones menores. Los cambios de cada versión se registran en `CHANGELOG.md`.
