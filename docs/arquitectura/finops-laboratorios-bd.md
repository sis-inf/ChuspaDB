# FinOps: costos de laboratorios locales vs bases de datos gestionadas en la nube

Comparación de costos mensuales estimados para ofrecer motores MySQL y
PostgreSQL a cursos completos, bajo tres escenarios de infraestructura.

## 1. Alcance

Se comparan tres escenarios para 30, 100 y 200 estudiantes:

- **Escenario A — Docker local en laboratorio.** Cada equipo del laboratorio
  levanta su propio contenedor con el motor de base de datos.
- **Escenario B — Servidor universitario centralizado.** Un servidor propio
  aloja una instancia compartida para todo el curso.
- **Escenario C — Bases gestionadas en la nube.** Amazon RDS o Google
  Cloud SQL administran el motor.

## 2. Supuestos

Todos los costos están en dólares estadounidenses y por mes. Las cifras son
estimaciones para comparar órdenes de magnitud, no cotizaciones.

### 2.1 Uso

| Supuesto | Valor |
|---|---|
| Carga horaria de laboratorio | 4 h por día, 20 días por mes |
| Horas de clase al mes | 80 h |
| Horas de un mes calendario | 730 h |
| Almacenamiento por estudiante | 1 GB |

### 2.2 Energía y hardware

| Supuesto | Valor | Origen |
|---|---|---|
| Tarifa eléctrica | 0,115 $us/kWh | Estimación para tarifa comercial en Bolivia. **Confirmar con la factura de la facultad.** |
| Consumo adicional por contenedor | 15 W | Estimación sobre equipos ya encendidos |
| Vida útil del servidor | 4 años | Criterio de amortización habitual |

### 2.3 Precios de nube

| Recurso | Precio | Fuente |
|---|---|---|
| RDS `db.t4g.micro`, us-east-1, bajo demanda | 12 $us/mes | Bytebase dbcost |
| RDS `db.t4g.small`, us-east-1, bajo demanda | 23 $us/mes | Bytebase dbcost |
| RDS `db.t4g.medium` | ~46 $us/mes | **Estimado** duplicando `small`. Confirmar en la calculadora de AWS |
| RDS `db.t4g.large` | ~92 $us/mes | **Estimado** duplicando `medium`. Confirmar en la calculadora de AWS |
| Almacenamiento RDS gp3 | ~0,115 $us/GB-mes | **No verificado.** Confirmar en la calculadora de AWS |
| Cloud SQL Enterprise, vCPU | 0,0413 $us/vCPU-hora | Google Cloud, us-central1 |
| Cloud SQL Enterprise, memoria | 0,007 $us/GiB-hora | Google Cloud, us-central1 |
| Cloud SQL, SSD | 0,000232877 $us/GiB-hora (~0,17 $us/GiB-mes) | Google Cloud, us-central1 |
| Cloud SQL `db-g1-small` | 0,035 $us/hora | Google Cloud, us-central1 |

Los precios de nube no incluyen transferencia de datos ni respaldos más allá
de la cuota gratuita. Los montos de RDS corresponden solo al cómputo.

## 3. Escenario A — Docker local en laboratorio

Los equipos ya están comprados y encendidos durante la clase, así que el
hardware es un costo hundido. El costo marginal es la energía adicional que
consume el contenedor.

Cálculo: `equipos × 15 W × 80 h ÷ 1000 × 0,115 $us/kWh`

| Estudiantes | Energía adicional | Licencias | Total mensual |
|---|---|---|---|
| 30 | 36 kWh → 4,14 $us | 0 $us | **~4 $us** |
| 100 | 120 kWh → 13,80 $us | 0 $us | **~14 $us** |
| 200 | 240 kWh → 27,60 $us | 0 $us | **~28 $us** |

MySQL (GPL) y PostgreSQL (licencia PostgreSQL) son libres: 0 $us en licencias.

**Limitación:** los datos viven en el equipo donde se creó el contenedor. Si
el estudiante cambia de máquina, pierde su base. No hay respaldo central.

## 4. Escenario B — Servidor universitario centralizado

Un servidor propio, encendido todo el mes, con una instancia compartida y un
esquema por estudiante.

| Concepto | 30 estudiantes | 100 estudiantes | 200 estudiantes |
|---|---|---|---|
| Equipo | 1.500 $us | 1.800 $us | 2.400 $us |
| Amortización (48 meses) | 31,25 $us | 37,50 $us | 50,00 $us |
| Consumo | 150 W → 12,59 $us | 200 W → 16,79 $us | 250 W → 20,99 $us |
| UPS y red | 5,00 $us | 5,00 $us | 5,00 $us |
| **Total mensual** | **~49 $us** | **~59 $us** | **~76 $us** |

No incluye el tiempo de administración, que existe y conviene contabilizar
aparte si la facultad asigna personal.

## 5. Escenario C — Bases gestionadas en la nube

### 5.1 Una instancia por estudiante

| Estudiantes | Instancias `db.t4g.micro` | Total mensual |
|---|---|---|
| 30 | 30 × 12 $us | **360 $us** |
| 100 | 100 × 12 $us | **1.200 $us** |
| 200 | 200 × 12 $us | **2.400 $us** |

Este modelo es inviable para un curso. Se incluye como referencia de lo que
cuesta no aplicar ninguna optimización.

### 5.2 Instancia compartida, un esquema por estudiante

| Estudiantes | Instancia | Cómputo | Almacenamiento | Total mensual |
|---|---|---|---|---|
| 30 | `db.t4g.small` | 23,00 $us | 30 GB → 3,45 $us | **~26 $us** |
| 100 | `db.t4g.medium` | 46,00 $us | 100 GB → 11,50 $us | **~58 $us** |
| 200 | `db.t4g.large` | 92,00 $us | 200 GB → 23,00 $us | **~115 $us** |

Compartir la instancia y separar por esquema reduce el costo **14 veces**
frente a una instancia por estudiante.

### 5.3 Instancia compartida más apagado nocturno

La instancia solo se mantiene encendida durante las 80 horas de clase, que
son el 11 % del mes. El almacenamiento se cobra igual aunque la instancia
esté detenida.

| Estudiantes | Cómputo (11 %) | Almacenamiento | Total mensual |
|---|---|---|---|
| 30 | 2,53 $us | 3,45 $us | **~6 $us** |
| 100 | 5,06 $us | 11,50 $us | **~17 $us** |
| 200 | 10,12 $us | 23,00 $us | **~33 $us** |

### 5.4 Equivalencia en Google Cloud SQL

Para 100 estudiantes, una instancia Enterprise de 2 vCPU y 8 GiB encendida
todo el mes: `(2 × 0,0413 + 8 × 0,007) × 730 = 101,18 $us`, más 100 GiB de
SSD a 0,17 $us = 17,00 $us. Total **~118 $us**.

Para 30 estudiantes, `db-g1-small` encendida todo el mes:
`0,035 × 730 = 25,55 $us`, más almacenamiento. Google aclara que los tipos
de núcleo compartido no están cubiertos por el SLA.

## 6. Tabla comparativa

Costo mensual estimado, en dólares:

| Escenario | 30 | 100 | 200 |
|---|---|---|---|
| A. Docker local en laboratorio | 4 | 14 | 28 |
| B. Servidor universitario centralizado | 49 | 59 | 76 |
| C1. Nube, una instancia por estudiante | 360 | 1.200 | 2.400 |
| C2. Nube, instancia compartida por esquema | 26 | 58 | 115 |
| C3. Nube, compartida más apagado nocturno | 6 | 17 | 33 |

## 7. Estrategias FinOps de optimización

1. **Instancias compartidas por esquema.** Una instancia para el curso y un
   esquema por estudiante. Es la medida de mayor impacto: reduce el costo 14
   veces frente a una instancia por persona.
2. **Apagado nocturno y de fin de semana.** Un laboratorio se usa 80 de las
   730 horas del mes. Detener la instancia fuera de ese horario recorta el
   cómputo en torno al 89 %. El almacenamiento se sigue cobrando.
3. **Dimensionamiento correcto.** Empezar con la instancia más pequeña y
   crecer con la demanda medida, no con la estimada.
4. **Cuotas de almacenamiento por estudiante.** Un límite de 1 GB evita que
   una carga masiva dispare la factura.
5. **Retención corta de respaldos.** Para datos de práctica, 1 a 7 días
   alcanza. Las copias de larga retención se cobran aparte.
6. **Purga al cierre del semestre.** Eliminar esquemas y respaldos cuando la
   materia termina.
7. **Etiquetado por materia y gestión.** Permite atribuir el gasto y detectar
   instancias olvidadas encendidas.
8. **Compromisos de uso.** Si la instancia queda encendida todo el año, las
   instancias reservadas o los committed use discounts bajan el precio, pero
   solo convienen cuando el uso es estable.

## 8. Recomendación para aulas universitarias

**Para enseñar SQL y modelado, usar Docker local en el laboratorio.** Es el
escenario más barato (4 a 28 $us mensuales), no depende de internet, y el
hardware ya está comprado. Que cada estudiante levante su propio contenedor
tiene además valor pedagógico: aprende a instalar y configurar el motor.

**Para materias donde el trabajo debe persistir entre clases**, como
proyectos integradores o trabajos en grupo, usar el servidor universitario
centralizado. Entre 49 y 76 $us mensuales, da respaldo central, acceso desde
cualquier equipo y control institucional de los datos.

**Reservar la nube para enseñar la nube.** Si el objetivo de la materia es
que el estudiante conozca servicios gestionados, usar RDS o Cloud SQL con
instancia compartida y apagado nocturno, que deja el costo entre 6 y 33 $us
mensuales. Fuera de ese caso, la nube cuesta más que las alternativas locales
sin aportar nada al aprendizaje de bases de datos.

**Lo que no se debe hacer** es dar una instancia gestionada por estudiante.
Para un curso de 200 personas eso son 2.400 $us al mes, más de treinta veces
el costo del servidor propio, para el mismo resultado pedagógico.
