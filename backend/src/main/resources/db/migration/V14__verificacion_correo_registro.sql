-- Etapa 22: verificación de correo de nuevos clientes.
-- Las cuentas anteriores y el administrador conservan su acceso.
ALTER TABLE usuario ADD COLUMN correo_verificado BOOLEAN NOT NULL DEFAULT TRUE;
CREATE TABLE verificacion_correo (
  usuario_id BIGINT PRIMARY KEY REFERENCES usuario(id) ON DELETE CASCADE,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  expira_en TIMESTAMPTZ NOT NULL,
  creado_en TIMESTAMPTZ NOT NULL,
  ventana_inicio TIMESTAMPTZ NOT NULL,
  envios_ventana INTEGER NOT NULL DEFAULT 1
);
