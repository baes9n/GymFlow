-- Datos fiscales y de contacto. Los registros antiguos se mantienen válidos.
ALTER TABLE usuario ADD COLUMN tipo_documento VARCHAR(12);
ALTER TABLE usuario ADD COLUMN numero_documento VARCHAR(20);
ALTER TABLE usuario ADD COLUMN provincia VARCHAR(100);
ALTER TABLE usuario ADD COLUMN ciudad VARCHAR(120);
ALTER TABLE usuario ADD COLUMN direccion VARCHAR(240);
ALTER TABLE usuario ADD CONSTRAINT chk_usuario_tipo_documento CHECK (tipo_documento IS NULL OR tipo_documento IN ('CEDULA','RUC','PASAPORTE'));
CREATE INDEX idx_usuario_documento ON usuario (numero_documento) WHERE numero_documento IS NOT NULL;

CREATE TABLE configuracion_negocio (
 id BIGINT PRIMARY KEY CHECK (id = 1),
 nombre_comercial VARCHAR(150) NOT NULL,
 razon_social VARCHAR(180),
 ruc VARCHAR(13),
 direccion VARCHAR(240),
 provincia VARCHAR(100),
 ciudad VARCHAR(120),
 telefono VARCHAR(30),
 correo VARCHAR(254),
 actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);
INSERT INTO configuracion_negocio (id, nombre_comercial) VALUES (1,'GymFlow — configura tu negocio');

-- Snapshot de emisor, receptor y servicio al momento de cada operación.
ALTER TABLE pago ADD COLUMN comprador_nombre VARCHAR(250);
ALTER TABLE pago ADD COLUMN comprador_documento VARCHAR(30);
ALTER TABLE pago ADD COLUMN comprador_direccion VARCHAR(280);
ALTER TABLE pago ADD COLUMN comprador_ciudad VARCHAR(120);
ALTER TABLE pago ADD COLUMN emisor_nombre VARCHAR(180);
ALTER TABLE pago ADD COLUMN emisor_razon_social VARCHAR(180);
ALTER TABLE pago ADD COLUMN emisor_ruc VARCHAR(13);
ALTER TABLE pago ADD COLUMN emisor_direccion VARCHAR(240);
ALTER TABLE pago ADD COLUMN emisor_ciudad VARCHAR(120);
ALTER TABLE pago ADD COLUMN emisor_telefono VARCHAR(30);
ALTER TABLE pago ADD COLUMN emisor_correo VARCHAR(254);
ALTER TABLE pago ADD COLUMN concepto_snapshot VARCHAR(140);
