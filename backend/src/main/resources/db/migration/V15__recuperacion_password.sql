-- Recuperación de contraseña: token de uso único y controles de frecuencia.
-- No altera contraseñas existentes ni modifica la verificación de correo.
CREATE TABLE recuperacion_password (
    usuario_id BIGINT PRIMARY KEY REFERENCES usuario(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expira_en TIMESTAMPTZ NOT NULL,
    creado_en TIMESTAMPTZ NOT NULL,
    ventana_inicio TIMESTAMPTZ NOT NULL,
    envios_ventana INTEGER NOT NULL DEFAULT 1
);
