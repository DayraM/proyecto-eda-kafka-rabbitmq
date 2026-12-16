-- =====================================================================
-- T18 · Modelo de datos del prototipo (PostgreSQL 17)
-- Un esquema por microservicio; ningún servicio consulta el esquema de otro.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS pedidos;
CREATE SCHEMA IF NOT EXISTS saga;
CREATE SCHEMA IF NOT EXISTS inventario;
CREATE SCHEMA IF NOT EXISTS cobranza;

-- ---------------------------------------------------------------------
-- PEDIDOS: el cuaderno de pedidos
-- ---------------------------------------------------------------------
CREATE TABLE pedidos.pedido (
    pedido_id       UUID PRIMARY KEY,
    transaction_id  UUID NOT NULL UNIQUE,
    cliente_nombre  VARCHAR(80)  NOT NULL,
    producto_id     VARCHAR(10)  NOT NULL,
    cantidad        INT          NOT NULL CHECK (cantidad BETWEEN 1 AND 5),
    monto_total     NUMERIC(10,2) NOT NULL CHECK (monto_total > 0),
    modalidad       VARCHAR(10)  NOT NULL CHECK (modalidad IN ('CONTADO','CUOTAS')),
    num_cuotas      INT          NOT NULL DEFAULT 1 CHECK (num_cuotas IN (1,2,3)),  -- contado: 1; sábanas: 2; cobertores: 3
    estado          VARCHAR(12)  NOT NULL DEFAULT 'PENDIENTE'
                    CHECK (estado IN ('PENDIENTE','COMPLETADO','RECHAZADO','CANCELADO','FALLIDO')),
    CHECK ((modalidad = 'CONTADO' AND num_cuotas = 1) OR (modalidad = 'CUOTAS' AND num_cuotas > 1)),
    creado_en       TIMESTAMP(3) NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- SAGA: el estado de cada compra y los tiempos que se miden
-- ---------------------------------------------------------------------
CREATE TABLE saga.transaccion (
    transaction_id  UUID PRIMARY KEY,
    pedido_id       UUID NOT NULL,
    estado          VARCHAR(12) NOT NULL DEFAULT 'PENDIENTE'
                    CHECK (estado IN ('PENDIENTE','RESERVADO','COMPLETADO','RECHAZADO','CANCELADO','FALLIDO')),
    paso_actual     VARCHAR(30) NOT NULL DEFAULT 'RESERVAR_INVENTARIO',
    inicio_ms       BIGINT NOT NULL,          -- hora de inicio en milisegundos (medición)
    fin_ms          BIGINT,                   -- hora de fin; vacía mientras está en curso
    broker          VARCHAR(10) NOT NULL CHECK (broker IN ('kafka','rabbitmq','http')),  -- http: solo verificación del prototipo
    corrida         VARCHAR(4),               -- R01 ... R18
    tipo_error      VARCHAR(40),              -- solo si termina FALLIDO
    -- datos de la compra que el orquestador necesita entre un paso y otro (T23)
    producto_id     VARCHAR(10),
    cantidad        INT,
    monto           NUMERIC(10,2),
    modalidad       VARCHAR(10),
    num_cuotas      INT
);
CREATE TABLE saga.evento_procesado (
    event_id     UUID PRIMARY KEY,            -- idempotencia: un mensaje repetido no se procesa dos veces
    procesado_en TIMESTAMP(3) NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- INVENTARIO: el control de existencias
-- ---------------------------------------------------------------------
CREATE TABLE inventario.producto (
    producto_id    VARCHAR(10) PRIMARY KEY,
    nombre         VARCHAR(60)  NOT NULL,
    medida         VARCHAR(12)  NOT NULL,
    precio_contado NUMERIC(8,2) NOT NULL CHECK (precio_contado > 0),
    precio_cuotas  NUMERIC(8,2) NOT NULL CHECK (precio_cuotas >= precio_contado),
    num_cuotas     INT NOT NULL CHECK (num_cuotas IN (2,3)),  -- cuotas mensuales del producto
    stock_inicial  INT NOT NULL CHECK (stock_inicial >= 0),
    stock_actual   INT NOT NULL CHECK (stock_actual >= 0),   -- regla: nunca vender de más
    version        INT NOT NULL DEFAULT 0                    -- para control de concurrencia (T19)
);
CREATE TABLE inventario.reserva (
    reserva_id      UUID PRIMARY KEY,
    transaction_id  UUID NOT NULL UNIQUE,                    -- una sola reserva por compra
    producto_id     VARCHAR(10) NOT NULL REFERENCES inventario.producto(producto_id),
    cantidad        INT NOT NULL CHECK (cantidad > 0),
    estado          VARCHAR(10) NOT NULL CHECK (estado IN ('RESERVADA','LIBERADA')),
    creado_en       TIMESTAMP(3) NOT NULL DEFAULT now()
);
CREATE TABLE inventario.evento_procesado (
    event_id     UUID PRIMARY KEY,
    procesado_en TIMESTAMP(3) NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- COBRANZA: la libreta de cobros (contado, cuotas y abonos)
-- ---------------------------------------------------------------------
CREATE TABLE cobranza.pago (
    pago_id         UUID PRIMARY KEY,
    transaction_id  UUID NOT NULL UNIQUE,                    -- regla: nunca cobrar dos veces
    monto           NUMERIC(10,2) NOT NULL CHECK (monto > 0),
    modalidad       VARCHAR(10) NOT NULL CHECK (modalidad IN ('CONTADO','CUOTAS')),
    num_cuotas      INT NOT NULL DEFAULT 1 CHECK (num_cuotas IN (1,2,3)),  -- contado: 1; sábanas: 2; cobertores: 3
    estado          VARCHAR(10) NOT NULL CHECK (estado IN ('APROBADO','RECHAZADO')),
    creado_en       TIMESTAMP(3) NOT NULL DEFAULT now()
);
CREATE TABLE cobranza.cuota (
    cuota_id         UUID PRIMARY KEY,
    pago_id          UUID NOT NULL REFERENCES cobranza.pago(pago_id),
    numero           INT NOT NULL CHECK (numero >= 1),
    monto            NUMERIC(10,2) NOT NULL CHECK (monto > 0),
    saldo_pendiente  NUMERIC(10,2) NOT NULL CHECK (saldo_pendiente >= 0),
    estado           VARCHAR(10) NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE','PAGADA')),
    UNIQUE (pago_id, numero)
);
CREATE TABLE cobranza.abono (
    abono_id  UUID PRIMARY KEY,
    cuota_id  UUID NOT NULL REFERENCES cobranza.cuota(cuota_id),
    monto     NUMERIC(10,2) NOT NULL CHECK (monto > 0),
    fecha     TIMESTAMP(3) NOT NULL DEFAULT now()
);
CREATE TABLE cobranza.evento_procesado (
    event_id     UUID PRIMARY KEY,
    procesado_en TIMESTAMP(3) NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- CATÁLOGO DE TEXTILES FASHION (precios al contado y a cuotas, USD;
-- existencias aproximadas de la empresa)
-- Antes de cada corrida se ejecuta corrida_c1_c2.sql o corrida_c3.sql.
-- ---------------------------------------------------------------------
INSERT INTO inventario.producto (producto_id, nombre, medida, precio_contado, precio_cuotas, num_cuotas, stock_inicial, stock_actual) VALUES
('SAB-01','Sábana',   '1½ plazas', 20.00, 30.00, 2,  80,  80),
('SAB-02','Sábana',   '2 plazas',  25.00, 35.00, 2, 100, 100),
('SAB-03','Sábana',   '3 plazas',  30.00, 42.00, 2,  60,  60),
('COB-01','Cobertor', '1½ plazas', 60.00, 80.00, 3,  50,  50),
('COB-02','Cobertor', '2 plazas',  60.00, 85.00, 3, 100, 100),
('COB-03','Cobertor', '2½ plazas', 70.00, 90.00, 3,  60,  60),
('COB-04','Cobertor', '3 plazas',  75.00, 95.00, 3,  70,  70);
