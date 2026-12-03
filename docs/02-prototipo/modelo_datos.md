# T18 · Modelo de datos del prototipo

> El script ejecutable está en `infra/init.sql` (PostgreSQL 17). Este documento explica qué guarda cada tabla y por qué.

## Principio

Un **esquema por microservicio** y ninguna consulta cruzada entre esquemas. Las compras se relacionan entre servicios solo por el `transaction_id`, igual que en un sistema distribuido real.

| Esquema | Tabla | Qué guarda | Control que aporta |
|---|---|---|---|
| pedidos | `pedido` | Cada compra, su modalidad de pago y su estado final | Cantidad de 1 a 5; solo estados válidos |
| saga | `transaccion` | Estado de cada compra y sus horas de inicio y fin (ms) | Fuente de latencia, TPS y concurrencia |
| saga, inventario, cobranza | `evento_procesado` | Mensajes ya atendidos | Idempotencia: un mensaje repetido se ignora |
| inventario | `producto` | Catálogo con precios (contado y cuotas) y existencias | `stock_actual` nunca negativo; `version` para control de concurrencia |
| inventario | `reserva` | Unidades apartadas por compra | Una reserva por transacción (`UNIQUE`) |
| cobranza | `pago` | Cobro al contado o plan de cuotas | Un pago por transacción (`UNIQUE`) |
| cobranza | `cuota`, `abono` | Cuotas, abonos y saldo pendiente | Saldo nunca negativo |

## Estados (iguales en todo el proyecto)

- Compra: `PENDIENTE` → `COMPLETADO` · `RECHAZADO` · `CANCELADO` · `FALLIDO` (la Saga usa además `RESERVADO` como paso intermedio).
- Reserva: `RESERVADA` · `LIBERADA` (compensación).
- Pago: `APROBADO` · `RECHAZADO`. Cuota: `PENDIENTE` · `PAGADA`.

## Catálogo

| Código | Producto | Medida | Contado (USD) | Cuotas (USD) | N.º de cuotas mensuales |
|---|---|---|---|---|---|
| SAB-01 | Sábana | 1½ plazas | 20 | 30 | 2 |
| SAB-02 | Sábana | 2 plazas | 25 | 35 | 2 |
| SAB-03 | Sábana | 3 plazas | 30 | 42 | 2 |
| COB-01 | Cobertor | 1½ plazas | 60 | 80 | 3 |
| COB-02 | Cobertor | 2 plazas | 60 | 85 | 3 |
| COB-03 | Cobertor | 2½ plazas | 70 | 90 | 3 |
| COB-04 | Cobertor | 3 plazas | 75 | 95 | 3 |

El precio que se cobra depende de la modalidad del pedido. Existencias aproximadas de la empresa: entre 50 y 100 unidades por producto (ver `infra/init.sql`).

Antes de cada corrida se prepara la base:
- **C1 y C2** (`infra/corrida_c1_c2.sql`): 150 000 unidades por producto (corrida de 5 min con 60 usuarios ≈ 108 000 unidades en total), para que no se agote durante la carga; así la diferencia medida es del broker.
- **C3** (`infra/corrida_c3.sql`): `COB-02` con sus 100 unidades reales; al agotarse, el sistema debe rechazar sin vender de más.

## Verificación

El script se probó en PostgreSQL: crea los 4 esquemas, las 11 tablas y carga los 7 productos sin errores; las consultas de `analisis/integridad.sql` se ejecutan sobre este modelo.
