-- Consolidate existing duplicate order lines before enforcing one line per variant.
DROP TABLE IF EXISTS pg_temp.fusion;

-- Different frozen prices cannot be represented by one line without changing the historical total.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM detalle_orden
        GROUP BY orden_id, variante_producto_id
        HAVING COUNT(*) > 1 AND COUNT(DISTINCT precio_unitario) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot merge duplicate order lines with different frozen unit prices';
    END IF;
END $$;

CREATE TEMP TABLE fusion AS
SELECT orden_id,
       variante_producto_id,
       MIN(id) AS keep_id,
       SUM(cantidad) AS cant,
       SUM(subtotal) AS sub
FROM detalle_orden
GROUP BY orden_id, variante_producto_id
HAVING COUNT(*) > 1;

UPDATE detalle_orden d
SET cantidad = f.cant,
    subtotal = f.sub
FROM fusion f
WHERE d.id = f.keep_id;

DELETE FROM detalle_orden d
USING fusion f
WHERE d.orden_id = f.orden_id
  AND d.variante_producto_id = f.variante_producto_id
  AND d.id <> f.keep_id;

ALTER TABLE detalle_orden
    ADD CONSTRAINT uq_detalle_orden_variante UNIQUE (orden_id, variante_producto_id);

UPDATE ordenes o
SET total = COALESCE((SELECT SUM(d.subtotal) FROM detalle_orden d WHERE d.orden_id = o.id), 0);

DROP TABLE fusion;
