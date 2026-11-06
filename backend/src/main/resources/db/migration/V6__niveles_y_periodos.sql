-- Ampliación no destructiva: planes históricos y sus pagos permanecen intactos.
ALTER TABLE plan ADD COLUMN nivel VARCHAR(16) NOT NULL DEFAULT 'LEGACY';
ALTER TABLE membresia ADD COLUMN nivel_contratado VARCHAR(16) NOT NULL DEFAULT 'PLUS';
ALTER TABLE pago ADD COLUMN periodo_meses INTEGER NOT NULL DEFAULT 1;
ALTER TABLE pago ADD COLUMN dias_contratados INTEGER NOT NULL DEFAULT 30;
ALTER TABLE pago ADD COLUMN nivel_snapshot VARCHAR(16) NOT NULL DEFAULT 'PLUS';
ALTER TABLE pago ADD COLUMN plan_nombre_snapshot VARCHAR(100);
-- Reconstrucción del dato histórico conocido para planes anteriores.
UPDATE pago p SET dias_contratados = pl.duracion_dias, plan_nombre_snapshot=pl.nombre FROM plan pl WHERE p.plan_id=pl.id;
ALTER TABLE plan ADD CONSTRAINT chk_plan_nivel CHECK (nivel IN ('LEGACY','BASIC','PLUS','PREMIUM'));
ALTER TABLE membresia ADD CONSTRAINT chk_membresia_nivel CHECK (nivel_contratado IN ('LEGACY','BASIC','PLUS','PREMIUM'));
ALTER TABLE pago ADD CONSTRAINT chk_pago_meses CHECK (periodo_meses IN (1,3,12));
CREATE UNIQUE INDEX uq_plan_nivel_comercial ON plan(nivel) WHERE nivel IN ('BASIC','PLUS','PREMIUM');
INSERT INTO plan (nombre, descripcion, precio_usd, duracion_dias, activo, nivel)
VALUES
(CASE WHEN EXISTS(SELECT 1 FROM plan WHERE lower(nombre)='basic') THEN 'Basic (GymFlow)' ELSE 'Basic' END,
 'Acceso libre al gimnasio, código QR e historial de asistencia', 25.00, 30, TRUE, 'BASIC'),
(CASE WHEN EXISTS(SELECT 1 FROM plan WHERE lower(nombre)='plus') THEN 'Plus (GymFlow)' ELSE 'Plus' END,
 'Acceso al gimnasio, entrenador, rutinas y seguimiento deportivo', 40.00, 30, TRUE, 'PLUS'),
(CASE WHEN EXISTS(SELECT 1 FROM plan WHERE lower(nombre)='premium') THEN 'Premium (GymFlow)' ELSE 'Premium' END,
 'Plus, evaluaciones y sesiones personales programadas', 65.00, 30, TRUE, 'PREMIUM');
