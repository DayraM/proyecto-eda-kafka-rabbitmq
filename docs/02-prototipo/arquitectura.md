# Arquitectura del prototipo

## Componentes
Orquestador Saga · Pedidos · Inventario · Cobranza · Interfaz web · Broker (Kafka o RabbitMQ) · PostgreSQL.

## Contrato de eventos (acordar el día 1)
| Evento / comando | Emisor | Receptor | Campos |
| --- | --- | --- | --- |
| ReservarInventario | Orquestador | Inventario | eventId, transactionId, productoId, cantidad, ts |
| InventarioReservado / InventarioRechazado | Inventario | Orquestador | eventId, transactionId, ts |
| ProcesarPago | Orquestador | Cobranza | eventId, transactionId, monto, modalidad (contado/cuotas), ts |
| PagoAprobado / PagoRechazado | Cobranza | Orquestador | eventId, transactionId, ts |
| LiberarInventario (compensación) | Orquestador | Inventario | eventId, transactionId, ts |

## Interfaz común de mensajería
`MensajeriaPort` con `publicar(destino, evento)` y `escuchar(destino, handler)`; implementaciones
`KafkaAdapter` (perfil `kafka`) y `RabbitAdapter` (perfil `rabbit`).

## Decisiones técnicas
| Decisión | Alternativas | Elegida | Por qué | Fuente |
| --- | --- | --- | --- | --- |
| Control de concurrencia de stock | optimista / pesimista | | | |
| Idempotencia | tabla de eventos procesados / clave única | | | |

## Configuración de brokers (lado a lado)
| Parámetro | Kafka | RabbitMQ | Diferencia inevitable |
| --- | --- | --- | --- |
| Particiones / colas | | | |
| Confirmación (acks / publisher confirms) | | | |
| Persistencia | | | |
| Consumidores | | | |
