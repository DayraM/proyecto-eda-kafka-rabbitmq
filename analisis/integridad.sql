-- Consultas de integridad (ajustar nombres de esquemas/tablas al prototipo)

-- 1. Sobreventa: unidades confirmadas por encima del stock inicial
SELECT p.producto_id,
       p.stock_inicial,
       COALESCE(SUM(r.cantidad), 0) AS unidades_confirmadas,
       GREATEST(COALESCE(SUM(r.cantidad), 0) - p.stock_inicial, 0) AS sobreventa
FROM inventario.producto p
LEFT JOIN inventario.reserva r
       ON r.producto_id = p.producto_id AND r.estado = 'CONFIRMADA'
GROUP BY p.producto_id, p.stock_inicial
HAVING COALESCE(SUM(r.cantidad), 0) > p.stock_inicial;

-- 2. Stock negativo
SELECT producto_id, stock_actual FROM inventario.producto WHERE stock_actual < 0;

-- 3. Pagos duplicados por transacción
SELECT transaction_id, COUNT(*) AS pagos
FROM cobranza.pago WHERE estado = 'APROBADO'
GROUP BY transaction_id HAVING COUNT(*) > 1;

-- 4. Reservas duplicadas por transacción
SELECT transaction_id, COUNT(*) AS reservas
FROM inventario.reserva
GROUP BY transaction_id HAVING COUNT(*) > 1;

-- 5. Coherencia: pedidos COMPLETADOS sin pago aprobado o sin reserva confirmada
SELECT o.transaction_id, o.estado
FROM pedidos.orden o
LEFT JOIN cobranza.pago pg ON pg.transaction_id = o.transaction_id AND pg.estado = 'APROBADO'
LEFT JOIN inventario.reserva r ON r.transaction_id = o.transaction_id AND r.estado = 'CONFIRMADA'
WHERE o.estado = 'COMPLETADA' AND (pg.transaction_id IS NULL OR r.transaction_id IS NULL);

-- 6. Pedidos CANCELADOS con reserva no liberada (compensación incompleta)
SELECT o.transaction_id
FROM pedidos.orden o
JOIN inventario.reserva r ON r.transaction_id = o.transaction_id
WHERE o.estado = 'CANCELADA' AND r.estado <> 'LIBERADA';
