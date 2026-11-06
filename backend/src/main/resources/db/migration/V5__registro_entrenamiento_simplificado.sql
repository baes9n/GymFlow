-- Guarda cómo se originaron las series. No cambia registros ni rutinas previas.
ALTER TABLE sesion
    ADD COLUMN modo_registro VARCHAR(24) NOT NULL DEFAULT 'MANUAL';
ALTER TABLE sesion
    ADD CONSTRAINT chk_sesion_modo_registro
    CHECK (modo_registro IN ('MANUAL','PLAN_CONFIRMADO'));
