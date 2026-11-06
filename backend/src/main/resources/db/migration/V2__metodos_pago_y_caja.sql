-- Etapa 09: pagos de prueba con tarjeta + caja manual.
-- La migracion V1 ya aplicada permanece intacta.
ALTER TABLE pago ADD COLUMN metodo_pago VARCHAR(24) NOT NULL DEFAULT 'SIMULADOR_LEGACY';
ALTER TABLE pago ADD COLUMN tarjeta_ultimos4 VARCHAR(4);
ALTER TABLE pago ADD COLUMN cajero_id BIGINT REFERENCES usuario(id);
ALTER TABLE pago ADD COLUMN recibido_usd NUMERIC(10,2);
ALTER TABLE pago ADD COLUMN cambio_usd NUMERIC(10,2);
ALTER TABLE pago ADD COLUMN observacion VARCHAR(240);
ALTER TABLE pago ADD CONSTRAINT chk_pago_metodo CHECK (metodo_pago IN ('SIMULADOR_LEGACY','TARJETA_PRUEBA','EFECTIVO'));
ALTER TABLE pago ADD CONSTRAINT chk_pago_tarjeta CHECK (tarjeta_ultimos4 IS NULL OR tarjeta_ultimos4 ~ '^[0-9]{4}$');
ALTER TABLE pago ADD CONSTRAINT chk_pago_caja CHECK (recibido_usd IS NULL OR recibido_usd >= 0);
ALTER TABLE pago ADD CONSTRAINT chk_pago_cambio CHECK (cambio_usd IS NULL OR cambio_usd >= 0);
CREATE INDEX idx_pago_cajero_creado ON pago (cajero_id, creado_en DESC);

-- El efectivo declarado cobrado se distingue de todas las pruebas academicas.
ALTER TABLE pago DROP CONSTRAINT chk_pago_entorno;
ALTER TABLE pago ADD CONSTRAINT chk_pago_entorno CHECK (entorno IN ('SIMULADO','REGISTRADO'));
CREATE INDEX idx_pago_procesado ON pago (procesado_en DESC);
