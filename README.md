# Kafka vs RabbitMQ en ventas simultáneas: análisis comparativo experimental

**Autoras:** Evelyn Condoy · Dayra Mosquera — **Tutor:** Ing. Freddy Tapia León, PhD
**Carrera:** Tecnologías de la Información (modalidad en línea), ESPE · Período sep 2026 – feb 2027

## En pocas palabras (para todo público)

Muchas microempresas, como *Textiles Fashion*, anotan sus ventas, su inventario y sus cobros en papel.
Cuando pasan a un sistema digital y muchas personas compran al mismo tiempo, el sistema puede volverse lento,
vender más productos de los que hay o cobrar dos veces.

Construimos un prototipo de tienda dividido en piezas pequeñas (pedidos, inventario y cobros) que se comunican
dejándose mensajes, como en una ventanilla de turnos. Probamos dos "ventanillas" distintas, **RabbitMQ** y
**Apache Kafka**, simulando muchas compras a la vez, y medimos cuál responde más rápido y cuál mantiene los datos correctos.

**Resultado principal:** _(completar al final: 3 frases con los hallazgos)_

## Objetivo general

Comparar experimentalmente el rendimiento y la concurrencia de un sistema distribuido orientado a eventos para la
gestión de transacciones comerciales, mediante pruebas de carga con RabbitMQ y Apache Kafka bajo escenarios de alta carga.

## Informe

El informe técnico completo está en `docs/03-evaluacion/`.

## Dónde está cada evidencia

| Objetivo específico | Evidencia teórica | Evidencia práctica |
| --- | --- | --- |
| OE1 – Fundamentos | `docs/01-fundamentos/` (matriz de literatura, marco teórico) | `docs/01-fundamentos/protocolo_experimental.md`, resultado del piloto |
| OE2 – Prototipo | `docs/02-prototipo/arquitectura.md` | `src/`, `infra/`, capturas y video |
| OE3 – Evaluación | `docs/03-evaluacion/informe_comparativo.md` | `experimentos/`, `analisis/` |

## Diseño experimental (18 corridas)

2 brokers × 3 condiciones × 3 repeticiones = 18 corridas.

| Condición | Escenario | Usuarios virtuales |
| --- | --- | --- |
| C1 | Carga distribuida | 10 |
| C2 | Carga distribuida | 60 |
| C3 | Alta contención (mismo producto) | 60 |

## Cómo ejecutarlo (parte técnica)

Requisitos: Docker y Docker Compose, Java 21, Maven, Apache JMeter 5.6+, Python 3.11 con Jupyter.

```bash
# 1. Levantar con Kafka (o --profile rabbit para RabbitMQ)
docker compose -f infra/docker-compose.yml --profile kafka up -d
# 2. Abrir la interfaz web
#    http://localhost:8080
# 3. Ejecutar una corrida (ejemplo C3 con Kafka, repetición 1)
jmeter -n -t experimentos/jmeter/C3_contencion_60vu.jmx -l experimentos/resultados/R01/jmeter.csv
# 4. Verificar integridad
psql -h localhost -U app -f analisis/integridad.sql > experimentos/resultados/R01/integridad.txt
```

_(Actualizar estos comandos cuando el prototipo esté listo.)_

## Glosario rápido

Ver `docs/glosario.md`.
