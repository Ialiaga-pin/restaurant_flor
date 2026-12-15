-- 1) Nueva columna nullable primero (para poder rellenar sin romper)
ALTER TABLE variantes_producto ADD COLUMN codigo VARCHAR(20);


UPDATE variantes_producto SET codigo = 'EMP-PINO'     WHERE id = 1;
UPDATE variantes_producto SET codigo = 'EMP-QUESO'    WHERE id = 2;
UPDATE variantes_producto SET codigo = 'EMP-NAPOL'    WHERE id = 3;
UPDATE variantes_producto SET codigo = 'PIZ-NAP'    WHERE id = 4;
UPDATE variantes_producto SET codigo = 'CHA-CLAS'     WHERE id = 6;
UPDATE variantes_producto SET codigo = 'BEB-COCA500'  WHERE id = 7;
UPDATE variantes_producto SET codigo = 'BEB-SPR500'   WHERE id = 8;
UPDATE variantes_producto SET codigo = 'BEB-AGUA500'  WHERE id = 9;

-- 3) Ahora sí: obligatorio, único y con formato controlado
ALTER TABLE variantes_producto ALTER COLUMN codigo SET NOT NULL;
ALTER TABLE variantes_producto ADD CONSTRAINT uq_variantes_codigo UNIQUE (codigo);
ALTER TABLE variantes_producto ADD CONSTRAINT chk_codigo_formato
    CHECK (codigo ~ '^[A-Z0-9-]+$');