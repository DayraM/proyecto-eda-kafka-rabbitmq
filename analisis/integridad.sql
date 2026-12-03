-- Consultas de integridad: se ejecutan al final de cada corrida.
-- Estados alineados con infra/init.sql y docs/02-prototipo/procesos_del_prototipo.md

-- 1. Stock negativo (no debería existir: la tabla lo impide con CHECK)
SELECT producto_id, stock_actual FROM inventario.producto WHERE stock_actual < 0;

-- 2. Sobreventa: unidades reservadas (no liberadas) por encima del stock inicial
SELECT p.producto_id, p.stock_inicial,
       COALESCE(SUM(r.cantidad), 0) AS unidades_vendidas,
       GREATEST(COALESCE(SUM(r.cantidad), 0) - p.stock_inicial, 0) AS sobreventa
FROM inventario.producto p
LEFT JOIN inventario.reserva r ON r.producto_id = p.producto_id AND r.estado = 'RESERVADA'
GROUP BY p.producto_id, p.stock_inicial
HAVING COALESCE(SUM(r.cantidad), 0) > p.stock_inicial;

-- 3. Cuadre de stock: stock_inicial - vendidas debe ser igual a stock_actual
SELECT p.producto_id, p.stock_inicial, p.stock_actual,
       p.stock_inicial - COALESCE(SUM(r.cantidad), 0) AS stock_esperado
FROM inventario.producto p
LEFT JOIN inventario.reserva r ON r.producto_id = p.producto_id AND r.estado = 'RESERVADA'
GROUP BY p.producto_id, p.stock_inicial, p.stock_actual
HAVING p.stock_actual <> p.stock_inicial - COALESCE(SUM(r.cantidad), 0);

-- 4. Cobros dobles (la restricción UNIQUE lo impide; se verifica igual)
SELECT transaction_id, COUNT(*) AS pagos
FROM cobranza.pago WHERE estado = 'APROBADO'
GROUP BY transaction_id HAVING COUNT(*) > 1;

-- 5. Compras COMPLETADAS sin pago aprobado (cada consulta en su esquema; se cruzan por transaction_id en Python)
SELECT transaction_id FROM saga.transaccion WHERE estado = 'COMPLETADO';
SELECT transaction_id FROM cobranza.pago WHERE estado = 'APROBADO';

-- 6. Compensación incompleta: compras CANCELADAS cuya reserva sigue RESERVADA
SELECT transaction_id FROM saga.transaccion WHERE estado = 'CANCELADO';
SELECT transaction_id FROM inventario.reserva WHERE estado = 'RESERVADA';

-- 7. Compras que quedaron a medias (sin hora de fin)
SELECT transaction_id, estado, paso_actual FROM saga.transaccion WHERE fin_ms IS NULL;
