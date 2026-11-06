-- Notificaciones duraderas, preferencias y cola de correo desacoplada del negocio.
CREATE TABLE notificacion_preferencia (
 usuario_id BIGINT PRIMARY KEY REFERENCES usuario(id) ON DELETE CASCADE,
 correo_activo BOOLEAN NOT NULL DEFAULT TRUE,
 rutinas BOOLEAN NOT NULL DEFAULT TRUE,
 alimentacion BOOLEAN NOT NULL DEFAULT TRUE,
 pagos BOOLEAN NOT NULL DEFAULT TRUE,
 membresias BOOLEAN NOT NULL DEFAULT TRUE,
 entrenadores BOOLEAN NOT NULL DEFAULT TRUE,
 citas BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE notificacion (
 id BIGSERIAL PRIMARY KEY,
 usuario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
 tipo VARCHAR(24) NOT NULL,
 titulo VARCHAR(140) NOT NULL,
 mensaje VARCHAR(750) NOT NULL,
 ruta VARCHAR(220) NOT NULL,
 clave_evento VARCHAR(170) NOT NULL,
 creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
 leida_en TIMESTAMPTZ,
 oculta_en TIMESTAMPTZ,
 email_estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
 email_intentos SMALLINT NOT NULL DEFAULT 0,
 email_proximo_intento TIMESTAMPTZ,
 email_enviado_en TIMESTAMPTZ,
 CONSTRAINT uq_notificacion_evento UNIQUE (usuario_id, clave_evento),
 CONSTRAINT chk_notificacion_email CHECK (email_estado IN ('PENDIENTE','ENVIANDO','REINTENTO','ENVIADO','OMITIDO','FALLIDO'))
);
CREATE INDEX idx_notificacion_usuario ON notificacion(usuario_id,creado_en DESC,id DESC) WHERE oculta_en IS NULL;
CREATE INDEX idx_notificacion_no_leida ON notificacion(usuario_id,id) WHERE leida_en IS NULL AND oculta_en IS NULL;
CREATE INDEX idx_notificacion_envio ON notificacion(email_proximo_intento,id)
 WHERE email_estado IN ('PENDIENTE','REINTENTO','ENVIANDO');
