

-- 1) USUARIOS
CREATE TABLE usuarios (
                          id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                          username       VARCHAR(50)  NOT NULL UNIQUE,
                          password_hash  VARCHAR(255) NOT NULL,              -- BCrypt, nunca texto plano
                          rol            VARCHAR(20)  NOT NULL CHECK (rol IN ('CAMARERO','MOD')),
                          activo         BOOLEAN      NOT NULL DEFAULT TRUE, -- soft delete
                          cambio_credenciales_pendiente BOOLEAN NOT NULL DEFAULT FALSE,
                          fecha_creacion TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                          ultimo_acceso  TIMESTAMPTZ
);

-- 2) PRODUCTOS
CREATE TABLE productos (
                           id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           nombre         VARCHAR(100) NOT NULL UNIQUE,
                           categoria      VARCHAR(50)  NOT NULL,
                           activo         BOOLEAN      NOT NULL DEFAULT TRUE,
                           fecha_creacion TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 3) VARIANTES
CREATE TABLE variantes_producto (
                                    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    producto_id     BIGINT        NOT NULL REFERENCES productos(id),
                                    nombre_variante VARCHAR(100)  NOT NULL,
                                    precio          NUMERIC(10,2) NOT NULL CHECK (precio >= 0),
                                    stock_inicial   INTEGER       NOT NULL DEFAULT 0 CHECK (stock_inicial >= 0),
                                    stock_actual    INTEGER       NOT NULL DEFAULT 0 CHECK (stock_actual >= 0), -- NUNCA negativo
                                    disponible      BOOLEAN       NOT NULL DEFAULT TRUE,
                                    fecha_creacion  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
                                    UNIQUE (producto_id, nombre_variante)  -- no repetir "Pino" dentro de Empanadas
);

-- 4) MESAS
CREATE TABLE mesas (
                       id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       numero               INTEGER     NOT NULL UNIQUE CHECK (numero > 0),
                       estado               VARCHAR(20) NOT NULL DEFAULT 'LIBRE'
                           CHECK (estado IN ('LIBRE','OCUPADA','PENDIENTE_PAGO')),
                       locked_by_usuario_id BIGINT REFERENCES usuarios(id),
                       locked_desde         TIMESTAMPTZ,
    -- coherencia: libre => sin bloqueo; ocupada => con camarero asignado
                       CHECK (
                           (estado = 'LIBRE' AND locked_by_usuario_id IS NULL AND locked_desde IS NULL)
                               OR (estado IN ('OCUPADA','PENDIENTE_PAGO') AND locked_by_usuario_id IS NOT NULL)
                           )
);

-- 5) ÓRDENES
CREATE TABLE ordenes (
                         id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         mesa_id        BIGINT        NOT NULL REFERENCES mesas(id),
                         camarero_id    BIGINT        REFERENCES usuarios(id),
                         estado         VARCHAR(20)   NOT NULL DEFAULT 'ABIERTA'
                             CHECK (estado IN ('ABIERTA','FINALIZADA','ANULADA')),
                         total          NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (total >= 0),
                         fecha_creacion TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
                         fecha_cierre   TIMESTAMPTZ,
    -- cerrada/anulada => debe tener fecha de cierre; abierta => no
                         CHECK ((estado IN ('FINALIZADA','ANULADA')) = (fecha_cierre IS NOT NULL))
);

--  BLINDAJE
CREATE UNIQUE INDEX uq_ordenes_mesa_abierta
    ON ordenes (mesa_id) WHERE estado = 'ABIERTA';

-- 6) DETALLE DE ORDEN
CREATE TABLE detalle_orden (
                               id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                               orden_id             BIGINT        NOT NULL REFERENCES ordenes(id) ON DELETE CASCADE,
                               variante_producto_id BIGINT        NOT NULL REFERENCES variantes_producto(id),
                               cantidad             INTEGER       NOT NULL CHECK (cantidad > 0),
                               precio_unitario      NUMERIC(10,2) NOT NULL CHECK (precio_unitario >= 0),
                               subtotal             NUMERIC(10,2) NOT NULL CHECK (subtotal >= 0),
                               precio_especial      BOOLEAN       NOT NULL DEFAULT FALSE,
                               fecha_agregado       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    -- la aritmética también la vigila la BD
                               CHECK (subtotal = cantidad * precio_unitario)
);

-- 7) SOLICITUDES DE CAMBIO DE PRECIO


CREATE TABLE solicitudes_cambio_precio (
                                           id                          BIGSERIAL PRIMARY KEY,
                                           detalle_orden_id            BIGINT NOT NULL REFERENCES detalle_orden(id) ON DELETE CASCADE,
                                           precio_nuevo                NUMERIC(10,2) NOT NULL CHECK (precio_nuevo > 0),
                                           cantidad                    INTEGER NOT NULL CHECK (cantidad > 0),
                                           motivo                      VARCHAR(200),
                                           estado                      VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                                               CHECK (estado IN ('PENDIENTE','APROBADA','RECHAZADA')),
                                           solicitada_por_usuario_id   BIGINT REFERENCES usuarios(id),
                                           resuelta_por_usuario_id     BIGINT REFERENCES usuarios(id),
                                           fecha_solicitud             TIMESTAMPTZ NOT NULL DEFAULT now(),
                                           fecha_resolucion            TIMESTAMPTZ
);

CREATE INDEX idx_solicitudes_estado ON solicitudes_cambio_precio (estado, fecha_solicitud);
-- solo UNA solicitud pendiente por línea de orden
CREATE UNIQUE INDEX uq_solicitud_pendiente
    ON solicitudes_cambio_precio (detalle_orden_id) WHERE estado = 'PENDIENTE';

-- 8) CIERRES DE DÍA: cabecera del reporte diario.
CREATE TABLE cierres_dia (
                             id                        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             fecha                     DATE          NOT NULL UNIQUE, -- un cierre por día
                             total_ventas              NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_ventas >= 0),
                             cantidad_ordenes          INTEGER       NOT NULL DEFAULT 0 CHECK (cantidad_ordenes >= 0),
                             cantidad_ordenes_anuladas INTEGER       NOT NULL DEFAULT 0 CHECK (cantidad_ordenes_anuladas >= 0),
                             archivo_excel_path        VARCHAR(255),
                             enviado_email             BOOLEAN       NOT NULL DEFAULT FALSE,
                             mod_cerro_id              BIGINT        REFERENCES usuarios(id),
                             fecha_cierre              TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- 9) DETALLE DEL CIERRE
CREATE TABLE detalle_cierre_dia (
                                    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                    cierre_dia_id        BIGINT        NOT NULL REFERENCES cierres_dia(id) ON DELETE CASCADE,
                                    variante_producto_id BIGINT        NOT NULL REFERENCES variantes_producto(id),
                                    cantidad_vendida     INTEGER       NOT NULL CHECK (cantidad_vendida >= 0),
                                    total_recaudado      NUMERIC(12,2) NOT NULL CHECK (total_recaudado >= 0),
                                    UNIQUE (cierre_dia_id, variante_producto_id)
);

-- ÍNDICES en FKs y columnas de filtro (Postgres NO los crea solo)
CREATE INDEX idx_variantes_producto   ON variantes_producto (producto_id);
CREATE INDEX idx_detalle_orden_orden  ON detalle_orden (orden_id);
CREATE INDEX idx_detalle_orden_var    ON detalle_orden (variante_producto_id);
CREATE INDEX idx_ordenes_estado_fecha ON ordenes (estado, fecha_cierre);
CREATE INDEX idx_solicitudes_estado   ON solicitudes_cambio_precio (estado);
CREATE INDEX idx_det_cierre_variante  ON detalle_cierre_dia (variante_producto_id);
