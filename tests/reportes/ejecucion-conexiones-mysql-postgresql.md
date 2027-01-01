# Informe de ejecución manual: conexiones MySQL y PostgreSQL

## 1. Información del entorno

| Campo | Información |
|---|---|
| Sistema operativo | Microsoft Windows NT 10.0.26300.0 |
| Java activo | 26.0.1 |
| JDK 25 | No confirmado |
| Maven | No localizado en PATH |
| Docker | No localizado en PATH |
| MySQL | No instalado ni verificado |
| PostgreSQL | No instalado ni verificado |
| Commit SHA | `1a3afa024f4600bfe0ba08612b56e2df2fa7e83c` |
| Rama | `test/manual-conexiones-mysql-postgresql` |

## 2. Estado de ejecución

**Estado general: BLOQUEADO.**

No fue posible iniciar la ejecución de las pruebas manuales debido a que Maven y Docker no están disponibles en el entorno. Además, la versión de Java activa es 26.0.1 y no se ha confirmado la disponibilidad del JDK 25 requerido por el plan.

No se declara ningún caso como aprobado o fallido porque no se ejecutaron las pruebas.

## 3. Resultados de los casos de prueba

| ID | Caso de prueba | Resultado | Observación |
|---|---|---|---|
| DB-REMOTO-01 | Conexión exitosa a MySQL | Bloqueado | Entorno no preparado |
| DB-REMOTO-02 | Conexión exitosa a PostgreSQL | Bloqueado | Entorno no preparado |
| DB-REMOTO-03 | Conexión MySQL con puerto incorrecto | Bloqueado | Aplicación no ejecutada |
| DB-REMOTO-04 | Conexión PostgreSQL con puerto incorrecto | Bloqueado | Aplicación no ejecutada |
| DB-REMOTO-05 | Conexión MySQL con host inaccesible | Bloqueado | Aplicación no ejecutada |
| DB-REMOTO-06 | Conexión PostgreSQL con host inaccesible | Bloqueado | Aplicación no ejecutada |
| DB-REMOTO-07 | Conexión MySQL con contraseña incorrecta | Bloqueado | Base de datos no preparada |
| DB-REMOTO-08 | Conexión PostgreSQL con contraseña incorrecta | Bloqueado | Base de datos no preparada |
| DB-REMOTO-09 | Conexión MySQL con base de datos inexistente | Bloqueado | Base de datos no preparada |
| DB-REMOTO-10 | Conexión PostgreSQL con base de datos inexistente | Bloqueado | Base de datos no preparada |
| DB-REMOTO-11 | Pérdida y recuperación de conexión MySQL | Bloqueado | Docker no disponible |
| DB-REMOTO-12 | Pérdida y recuperación de conexión PostgreSQL | Bloqueado | Docker no disponible |
| DB-REMOTO-13 | Cierre limpio de conexión MySQL | Bloqueado | Base de datos no preparada |
| DB-REMOTO-14 | Cierre limpio de conexión PostgreSQL | Bloqueado | Base de datos no preparada |
| DB-REMOTO-15 | Conexión PostgreSQL con contraseña vacía | Bloqueado | Base de datos no preparada |

## 4. Evidencias

Directorio destinado a las evidencias:

`tests/manuales/evidencias/conexiones-mysql-postgresql/`

No se generaron evidencias de ejecución porque las pruebas no pudieron iniciarse.

## 5. Incidencias

No se registran bugs funcionales confirmados. La falta de herramientas impide evaluar el comportamiento de la aplicación.

## 6. Conclusión

La ejecución manual de los 15 casos queda pendiente de preparar el entorno con JDK 25, Maven y Docker, y de disponer de los servicios MySQL y PostgreSQL.

Los resultados deberán actualizarse después de ejecutar cada caso y recopilar sus evidencias correspondientes.