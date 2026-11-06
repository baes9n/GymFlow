-- GymFlow / correccion posterior a V8.
-- V8 definio CHAR(64), mientras que la entidad CambioCorreo.java espera VARCHAR(64).
-- NO modificar V8: ya fue ejecutada por Flyway en las instalaciones existentes.
ALTER TABLE cambio_correo
    ALTER COLUMN token_hash TYPE VARCHAR(64)
    USING BTRIM(token_hash);
