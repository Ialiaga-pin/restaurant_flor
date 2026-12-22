-- Permite varias líneas del mismo producto en una orden cuando tienen precios distintos.
ALTER TABLE detalle_orden
    DROP CONSTRAINT IF EXISTS uq_detalle_orden_variante;

ALTER TABLE detalle_orden
    ADD COLUMN IF NOT EXISTS precio_especial BOOLEAN NOT NULL DEFAULT FALSE;

-- Las solicitudes antiguas representan todas las unidades que tenía su línea.
ALTER TABLE solicitudes_cambio_precio
    ADD COLUMN IF NOT EXISTS cantidad INTEGER;

UPDATE solicitudes_cambio_precio s
SET cantidad = d.cantidad
FROM detalle_orden d
WHERE s.detalle_orden_id = d.id
  AND s.cantidad IS NULL;

ALTER TABLE solicitudes_cambio_precio
    ALTER COLUMN cantidad SET NOT NULL,
    ALTER COLUMN cantidad SET DEFAULT 1,
    ADD CONSTRAINT ck_solicitud_cantidad CHECK (cantidad > 0);
