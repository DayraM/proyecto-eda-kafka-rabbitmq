# Protocolo experimental

## Variables
- **Independientes:** broker (Kafka / RabbitMQ); condición (C1, C2, C3).
- **Dependientes:** TPS de éxito, latencia p95/p99 de la Saga, % fallo técnico, sobreventas, duplicados, CPU/RAM.
- **Controladas:** código, reglas de negocio, datos iniciales, hardware, límites de contenedores.

## Condiciones
| Condición | Escenario | VU | Productos involucrados |
| --- | --- | --- | --- |
| C1 | Distribuida | 10 | todos |
| C2 | Distribuida | 60 | todos |
| C3 | Alta contención | 60 | 1 producto con stock limitado |

## Procedimiento por corrida
1. `docker compose down -v` y levantar el broker de la corrida.
2. Cargar datos iniciales (`infra/init.sql`) y verificar stock.
3. Calentamiento: 60 s (no se mide).
4. Medición: 180 s.
5. Guardar CSV de JMeter, logs del orquestador y salida de `analisis/integridad.sql` en `experimentos/resultados/Rxx/`.
6. Llenar la fila en `experimentos/registro_corridas.csv` y una entrada en la bitácora.

## Orden de las 18 corridas
Alternar o sortear antes de empezar (completar):

| Corrida | Broker | Condición | Repetición |
| --- | --- | --- | --- |
| R01 | | | |

## Entorno (completar)
CPU: · RAM: · SO: · Docker: · Kafka: · RabbitMQ: · PostgreSQL: · JMeter:

## Prueba piloto
Niveles probados: 10 / 30 / 60 VU. Resultado y ajustes: _(completar)_.
