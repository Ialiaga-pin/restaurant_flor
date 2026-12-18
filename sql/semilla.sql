--SE VA A CAMBIAR

-- pgcrypto nos permite generar hashes BCrypt reales desde SQL
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Ejecutar con psql. Las contraseñas se solicitan sin mostrarse y no quedan escritas en este archivo.
\prompt 'Usuario inicial MOD: ' mod_username
\prompt -s 'Contraseña temporal MOD: ' mod_password
\prompt 'Usuario inicial CAMARERO: ' camarero_username
\prompt -s 'Contraseña temporal CAMARERO: ' camarero_password

INSERT INTO usuarios (username, password_hash, rol, cambio_credenciales_pendiente) VALUES
                                                        (:'mod_username', crypt(:'mod_password', gen_salt('bf', 10)), 'MOD', TRUE),
                                                        (:'camarero_username', crypt(:'camarero_password', gen_salt('bf', 10)), 'CAMARERO', TRUE);

-- Catálogo base de tu restaurante
INSERT INTO productos (nombre, categoria) VALUES
                                              ('Empanadas','Empanadas'), ('Pizza','Pizza'),
                                              ('Chaparrita','Chaparrita'), ('Bebestibles','Bebestibles');

INSERT INTO variantes_producto (producto_id, nombre_variante, precio, stock_inicial, stock_actual) VALUES
                                                                                                       (1,'Pino',1500,50,50), (1,'Queso',1500,30,30), (1,'Napolitana',1600,20,20),
                                                                                                       (2,'Mozzarella',6000,10,10), (2,'Pepperoni',7000,10,10),
                                                                                                       (3,'Clásica',3500,15,15),
                                                                                                       (4,'Coca-Cola 500ml',1200,40,40), (4,'Sprite 500ml',1200,40,40), (4,'Agua mineral 500ml',900,30,30);

-- Las 13 mesas, de una sola vez
INSERT INTO mesas (numero) SELECT generate_series(1,13);
