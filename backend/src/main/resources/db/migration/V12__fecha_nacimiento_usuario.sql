-- Fecha de nacimiento: dato personal, independiente de facturación.
-- Nulo para cuentas existentes y usuarios creados antes de la Etapa 19.
ALTER TABLE usuario ADD COLUMN fecha_nacimiento DATE;
