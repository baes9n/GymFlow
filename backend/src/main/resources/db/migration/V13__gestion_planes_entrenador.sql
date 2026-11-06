-- Los planes borrados no aparecen en la interfaz, pero conservamos las trazas históricas.
ALTER TABLE plan_alimentario ADD COLUMN oculto BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE plan_alimentario ADD COLUMN actualizado_en TIMESTAMPTZ NULL;
CREATE INDEX idx_plan_alimentario_visibles ON plan_alimentario(cliente_id, creado_en DESC) WHERE oculto = FALSE;
