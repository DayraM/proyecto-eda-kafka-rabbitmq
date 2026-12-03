# T17 · Procesos de Textiles Fashion que representa el prototipo

> Documento de análisis (OE2). Define **qué** hace la tienda en el prototipo antes de diseñar los modelos (T18) y el código (T19).

## 1. Contexto

Textiles Fashion vende **sábanas** (1½, 2 y 3 plazas) y **cobertores** (1½, 2, 2½ y 3 plazas). Cada producto tiene un precio al contado y otro a cuotas. Hoy registra en papel tres cosas: **los pedidos de los clientes**, **las existencias de cada producto** y **los cobros**, que pueden ser **al contado** o **a cuotas** (con abonos y saldo pendiente). El prototipo digitaliza estos tres registros, cada uno en su propio microservicio, y una compra los recorre en orden mediante una **Saga orquestada**.

## 2. Registros de la empresa que se usan

| Registro en papel | Qué contiene | Dónde queda en el prototipo |
|---|---|---|
| Cuaderno de pedidos | Fecha, cliente, producto, cantidad, total | Microservicio **Pedidos** |
| Control de existencias | Producto (código, nombre, medida), precio al contado, precio a cuotas, unidades | Microservicio **Inventario** |
| Libreta de cobros | Venta, modalidad (contado/cuotas), abonos, saldo | Microservicio **Cobranza** |

## 3. Procesos dentro del alcance

| N.º | Proceso | Quién lo hace | Resultado posible |
|---|---|---|---|
| PR1 | **Registrar una compra** (pedido de un producto con su cantidad y modalidad de pago) | Pedidos + Orquestador | Pedido creado en estado PENDIENTE |
| PR2 | **Reservar el producto** (validar y descontar existencias de forma atómica) | Inventario | RESERVADO, o RECHAZADO si no hay stock |
| PR3 | **Cobrar** al contado o registrar el plan de cuotas | Cobranza | PAGO APROBADO o PAGO RECHAZADO |
| PR4 | **Compensar** (devolver las unidades si el cobro falla) | Orquestador → Inventario | CANCELADO, con el stock restituido |
| PR5 | **Registrar un abono** a una venta a cuotas | Cobranza | Saldo pendiente actualizado |
| PR6 | **Consultar** pedidos con su estado, existencias y saldos pendientes | Los tres servicios (lectura) | Información para la interfaz y el monitoreo |

PR1 a PR4 forman **la transacción comercial distribuida**, que es lo que se mide en los experimentos. PR5 y PR6 son operaciones de apoyo para que el prototipo sea útil al negocio; no forman parte de la Saga.

## 4. Flujo de una compra (Saga orquestada)

```
Cliente ──► Pedidos: crea pedido (PENDIENTE)
              │
              ▼
          Orquestador ──ReservarInventario──► Inventario
              ◄──InventarioReservado / InventarioRechazado──
              │
     ┌────────┴─────────┐
  Rechazado          Reservado
  (sin stock)            │
     ▼                   ▼
  RECHAZADO    Orquestador ──ProcesarPago──► Cobranza
                   ◄──PagoAprobado / PagoRechazado──
                         │
              ┌──────────┴──────────┐
           Aprobado             Rechazado
              ▼                     ▼
     COMPLETADO       Orquestador ──LiberarInventario──► Inventario
                                    ▼
                                CANCELADO
```

Estados finales posibles de una compra:

| Estado | Significado | ¿Cuenta como error técnico? |
|---|---|---|
| COMPLETADO | Se reservó el producto y se cobró al contado, o se aprobó el plan de cuotas (el saldo queda pendiente en Cobranza) | No |
| RECHAZADO | No había unidades suficientes | No (rechazo de negocio) |
| CANCELADO | El cobro falló y se devolvió el stock | No (rechazo de negocio) |
| FALLIDO | Error técnico: tiempo de espera agotado, servicio caído, mensaje perdido | **Sí** |

## 5. Reglas de negocio

1. **Nunca vender más de lo que hay:** el stock de un producto no puede quedar negativo (sobreventa = 0).
2. **Nunca cobrar dos veces:** si el broker entrega un mensaje repetido, se ignora (idempotencia por `eventId`).
3. **Un pedido tiene un solo producto** con su cantidad (1 a 5 unidades). Así cada compra es comparable entre corridas.
4. **Modalidad de pago:** contado (1 pago, precio al contado) o cuotas mensuales al precio a cuotas: **2 cuotas para sábanas y 3 para cobertores**. En cuotas, la compra termina en COMPLETADO al aprobarse el plan; el saldo queda pendiente y los abonos posteriores (PR5) lo reducen. Así la latencia medida es la de la compra, no la de los meses de pago.
5. **Pago simulado:** no hay pasarela real. Cobranza rechaza un porcentaje fijo de pagos (por ejemplo, 10 %), con semilla fija, para ejercitar la compensación igual en ambos brokers.
6. **Toda compra termina** en uno de los cuatro estados finales. Si después de un tiempo máximo sigue sin terminar, se marca FALLIDO.

## 6. Fuera del alcance

- Facturación electrónica (SRI) y emisión de comprobantes.
- Envíos y logística.
- Pasarela de pago real y datos de tarjetas.
- Compras a proveedores y reposición de inventario.
- Gestión de usuarios con roles complejos.

## 7. Relación con la medición (OE3)

| Proceso | Qué se mide |
|---|---|
| PR1–PR4 (compra completa) | TPS, latencia p95/p99, concurrencia real, % de error técnico |
| PR2 (reserva) | Sobreventa en la condición de alta contención (C3) |
| PR3 (cobro) | Cobros duplicados |
| PR4 (compensación) | Que el stock final cuadre con las ventas completadas |
