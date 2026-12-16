-- T23 · Cambios en saga.transaccion para el orquestador (se ejecuta UNA vez sobre la base existente)
-- 1) El orquestador guarda los datos de la compra que necesita entre un paso y otro
--    (producto, cantidad, monto y modalidad), para no depender de la memoria si se reinicia.
-- 2) Se acepta broker = 'http', que se usa solo para verificar el prototipo antes de los brokers;
--    las 18 corridas del experimento usan 'kafka' o 'rabbitmq'.
-- Uso (PowerShell, dentro de infra):  Get-Content migracion_t23.sql | docker exec -i tf-postgres psql -U tf -d textiles
ALTER TABLE saga.transaccion
    ADD COLUMN IF NOT EXISTS producto_id VARCHAR(10),
    ADD COLUMN IF NOT EXISTS cantidad    INT,
    ADD COLUMN IF NOT EXISTS monto       NUMERIC(10,2),
    ADD COLUMN IF NOT EXISTS modalidad   VARCHAR(10),
    ADD COLUMN IF NOT EXISTS num_cuotas  INT;
ALTER TABLE saga.transaccion DROP CONSTRAINT IF EXISTS transaccion_broker_check;
ALTER TABLE saga.transaccion ADD CONSTRAINT transaccion_broker_check CHECK (broker IN ('kafka','rabbitmq','http'));
