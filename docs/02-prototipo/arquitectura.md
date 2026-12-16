# Arquitectura del prototipo

## Componentes
Orquestador Saga · Pedidos · Inventario · Cobranza · Interfaz web · Broker (Kafka o RabbitMQ) · PostgreSQL.

## Contrato de mensajes (implementado en la fase 3)
Los nombres son los mismos en los dos brokers: en Kafka son **temas** (3 particiones, clave = `transactionId`)
y en RabbitMQ son **colas durables** (intercambio por defecto). Cada mensaje viaja como texto JSON.

| Canal | Emisor → Receptor | Campos |
| --- | --- | --- |
| `pedido.creado` | Pedidos → Orquestador | transactionId, pedidoId, productoId, cantidad, monto, modalidad, numCuotas, inicioMs |
| `inventario.reservar` | Orquestador → Inventario | transactionId, productoId, cantidad |
| `inventario.liberar` (compensación) | Orquestador → Inventario | transactionId |
| `inventario.respuesta` | Inventario → Orquestador | transactionId, resultado (RESERVADO, RECHAZADO o LIBERADO) |
| `cobranza.cobrar` | Orquestador → Cobranza | transactionId, monto, modalidad, numCuotas |
| `cobranza.respuesta` | Cobranza → Orquestador | transactionId, estado (APROBADO o RECHAZADO) |
| `pedido.estado` | Orquestador → Pedidos | transactionId, estado final |

La idempotencia se basa en el `transactionId`: es único en reservas y pagos, y la Saga solo avanza si la
compra está en el estado y paso esperados; un mensaje repetido no produce una segunda reserva ni un segundo cobro.

## Cómo se elige el broker
Propiedad `broker` en los cuatro servicios: `http` (verificación), `kafka` o `rabbitmq`.
Se pasa al arrancar (`--broker=kafka`); los cuatro deben usar el mismo. Cada servicio tiene una clase
por broker (por ejemplo `KafkaMensajeria` y `RabbitMensajeria` en el orquestador) y todas llaman a la misma
lógica de negocio. Consumidores por servicio: `mensajeria.consumidores=3` en ambos brokers.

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
