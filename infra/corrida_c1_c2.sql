-- Preparar una corrida de las condiciones C1 o C2 (compras repartidas entre los 7 productos).
-- Borra las compras de la corrida anterior y deja 150 000 unidades por producto (cálculo en la sección 3.4.4 del informe):
-- así se mide el broker y no el momento en que se acaba la mercadería.
-- Uso (PowerShell, dentro de infra):  Get-Content corrida_c1_c2.sql | docker exec -i tf-postgres psql -U tf -d textiles
TRUNCATE pedidos.pedido, saga.transaccion, saga.evento_procesado,
         inventario.reserva, inventario.evento_procesado,
         cobranza.abono, cobranza.cuota, cobranza.pago, cobranza.evento_procesado;
UPDATE inventario.producto SET stock_inicial = 150000, stock_actual = 150000, version = 0;
