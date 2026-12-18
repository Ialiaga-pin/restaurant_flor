ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS cambio_credenciales_pendiente BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE usuarios
SET cambio_credenciales_pendiente = TRUE;
