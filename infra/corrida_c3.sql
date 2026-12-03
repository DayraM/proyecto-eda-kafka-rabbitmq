-- Preparar una corrida de la condición C3 (los 60 usuarios compran COB-02).
-- Borra las compras anteriores y deja el COB-02 con sus 100 unidades reales:
-- cuando se agoten, el sistema debe rechazar sin vender de más (sobreventa = 0).
-- Uso (PowerShell, dentro de infra):  Get-Content corrida_c3.sql | docker exec -i tf-postgres psql -U tf -d textiles
TRUNCATE pedidos.pedido, saga.transaccion, saga.evento_procesado,
         inventario.reserva, inventario.evento_procesado,
         cobranza.abono, cobranza.cuota, cobranza.pago, cobranza.evento_procesado;
UPDATE inventario.producto SET stock_inicial = 100, stock_actual = 100, version = 0 WHERE producto_id = 'COB-02';
