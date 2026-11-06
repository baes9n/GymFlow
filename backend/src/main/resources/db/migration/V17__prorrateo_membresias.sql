-- Prorrateo auditable desde V17: las nuevas compras registran tramos de valor prepagado.
-- Los contratos anteriores se estiman al primer cambio; nunca se borran historiales.
CREATE TABLE tramo_membresia (
    id BIGSERIAL PRIMARY KEY,
    membresia_id BIGINT NOT NULL REFERENCES membresia(id) ON DELETE CASCADE,
    inicio_en TIMESTAMPTZ NOT NULL,
    fin_en TIMESTAMPTZ NOT NULL,
    valor_usd NUMERIC(12,4) NOT NULL,
    periodo_meses INTEGER NOT NULL,
    CONSTRAINT chk_tramo_fechas CHECK (fin_en > inicio_en),
    CONSTRAINT chk_tramo_valor CHECK (valor_usd >= 0),
    CONSTRAINT chk_tramo_meses CHECK (periodo_meses IN (1,3,12))
);
CREATE INDEX idx_tramo_membresia ON tramo_membresia(membresia_id,inicio_en);
ALTER TABLE pago ADD COLUMN tipo_operacion VARCHAR(16);
ALTER TABLE pago ADD COLUMN modalidad_cambio VARCHAR(20);
ALTER TABLE pago ADD COLUMN credito_aplicado_usd NUMERIC(12,2);
ALTER TABLE pago ADD COLUMN costo_mejora_usd NUMERIC(12,2);
ALTER TABLE pago ADD COLUMN costo_extension_usd NUMERIC(12,2);
ALTER TABLE pago ADD COLUMN vence_antes TIMESTAMPTZ;
ALTER TABLE pago ADD COLUMN vence_despues TIMESTAMPTZ;
