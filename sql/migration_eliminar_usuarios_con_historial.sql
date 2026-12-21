-- Permite eliminar usuarios y conservar órdenes y cierres sin atribución a una cuenta borrada.
ALTER TABLE ordenes ALTER COLUMN camarero_id DROP NOT NULL;
ALTER TABLE cierres_dia ALTER COLUMN mod_cerro_id DROP NOT NULL;
