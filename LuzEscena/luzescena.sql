-- =============================================================================
-- LuzEscena · script de creación de la base de datos y datos ficticios de prueba
-- Motor: MySQL 8.0.16 o superior (necesario para que se respeten las restricciones CHECK)
--
-- Cómo ejecutarlo en MySQL Workbench:
--   File > Open SQL Script... > seleccione este archivo > ícono del rayo (Execute).
--
-- ATENCIÓN: el script borra y vuelve a crear las tablas, por lo que reinicia los datos.
-- =============================================================================

CREATE DATABASE IF NOT EXISTS luzescena
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE luzescena;

DROP TABLE IF EXISTS foco_led;
DROP TABLE IF EXISTS proyector;
DROP TABLE IF EXISTS reserva_iluminacion;
DROP TABLE IF EXISTS organizador;

-- -----------------------------------------------------------------------------
-- Organizador (entidad relacionada, C4): un organizador tiene 0..N solicitudes.
-- -----------------------------------------------------------------------------
CREATE TABLE organizador (
    codigo  VARCHAR(8)   NOT NULL,
    nombre  VARCHAR(100) NOT NULL,
    correo  VARCHAR(120) NOT NULL,
    CONSTRAINT pk_organizador PRIMARY KEY (codigo),
    CONSTRAINT ck_organizador_codigo CHECK (codigo REGEXP '^ENT-[0-9]{4}$'),
    CONSTRAINT ck_organizador_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    CONSTRAINT ck_organizador_correo CHECK (correo REGEXP '^[^@ ]+@[^@ ]+[.][^@ ]+$')
) ENGINE = InnoDB;

-- -----------------------------------------------------------------------------
-- Solicitud (supertipo ReservaIluminacion, C1): atributos comunes a todos los tipos.
-- Cada solicitud pertenece a exactamente un organizador (FK obligatoria).
-- -----------------------------------------------------------------------------
CREATE TABLE reserva_iluminacion (
    codigo              VARCHAR(8)   NOT NULL,
    descripcion         VARCHAR(200) NOT NULL,
    cantidad_jornadas   INT          NOT NULL,
    estado              VARCHAR(12)  NOT NULL DEFAULT 'PENDIENTE',
    tipo                VARCHAR(10)  NOT NULL,
    codigo_organizador  VARCHAR(8)   NOT NOT NULL,
    CONSTRAINT pk_reserva PRIMARY KEY (codigo),
    CONSTRAINT fk_reserva_organizador FOREIGN KEY (codigo_organizador) REFERENCES organizador (codigo),
    CONSTRAINT ck_reserva_codigo CHECK (codigo REGEXP '^LUZ-[0-9]{4}$'),
    CONSTRAINT ck_reserva_descripcion CHECK (CHAR_LENGTH(TRIM(descripcion)) > 0),
    CONSTRAINT ck_reserva_jornadas CHECK (cantidad_jornadas BETWEEN 1 AND 100),
    CONSTRAINT ck_reserva_estado CHECK (estado IN ('PENDIENTE', 'EN_PROCESO', 'FINALIZADA')),
    CONSTRAINT ck_reserva_tipo CHECK (tipo IN ('FOCO_LED', 'PROYECTOR'))
) ENGINE = InnoDB;

CREATE INDEX idx_reserva_organizador ON reserva_iluminacion (codigo_organizador);

-- -----------------------------------------------------------------------------
-- Subtipo FocoLED: comparte la clave con la solicitud (relación 1:1 con el supertipo).
-- -----------------------------------------------------------------------------
CREATE TABLE foco_led (
    codigo          VARCHAR(8)  NOT NULL,
    potencia_watts  INT         NOT NULL,
    montaje         VARCHAR(10) NOT NULL,
    CONSTRAINT pk_foco_led PRIMARY KEY (codigo),
    CONSTRAINT fk_foco_reserva FOREIGN KEY (codigo) REFERENCES reserva_iluminacion (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_foco_potencia CHECK (potencia_watts BETWEEN 1 AND 500),
    CONSTRAINT ck_foco_montaje CHECK (montaje IN ('BASICO', 'REFORZADO'))
) ENGINE = InnoDB;

-- -----------------------------------------------------------------------------
-- Subtipo Proyector: comparte la clave con la solicitud (relación 1:1 con el supertipo).
-- -----------------------------------------------------------------------------
CREATE TABLE proyector (
    codigo      VARCHAR(8)  NOT NULL,
    resolucion  VARCHAR(10) NOT NULL,
    soporte     VARCHAR(10) NOT NULL,
    CONSTRAINT pk_proyector PRIMARY KEY (codigo),
    CONSTRAINT fk_proyector_reserva FOREIGN KEY (codigo) REFERENCES reserva_iluminacion (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_proyector_resolucion CHECK (resolucion IN ('HD', 'FULL_HD')),
    CONSTRAINT ck_proyector_soporte CHECK (soporte IN ('MESA', 'TRIPODE'))
) ENGINE = InnoDB;

-- -----------------------------------------------------------------------------
-- Datos ficticios de prueba
-- LUZ-0001 y LUZ-0002 reproducen los ejemplos de cálculo de la sección 4 del caso:
--   LUZ-0001 = 2 x 10 x 150           = $3.000
--   LUZ-0002 = 3 x (3.500 + 500)      = $12.000
-- Hay solicitudes en los tres estados para probar los estilos por estado (I2) y la regla R1.
-- -----------------------------------------------------------------------------
INSERT INTO organizador (codigo, nombre, correo) VALUES
    ('ENT-0001', 'Productora Aurora',    'contacto@aurora.example.com'),
    ('ENT-0002', 'Eventos Costa Norte',  'info@costanorte.example.com'),
    ('ENT-0003', 'Teatro Casa Luna',     'reservas@casaluna.example.com'),
    ('ENT-0004', 'Festivales del Sur',   'produccion@festivalessur.example.com');

INSERT INTO reserva_iluminacion (codigo, descripcion, cantidad_jornadas, estado, tipo, codigo_organizador) VALUES
    ('LUZ-0001', 'Iluminación del escenario principal', 2, 'PENDIENTE',  'FOCO_LED',  'ENT-0001'),
    ('LUZ-0002', 'Proyección de video en sala de eventos', 3, 'EN_PROCESO', 'PROYECTOR', 'ENT-0001'),
    ('LUZ-0003', 'Foco de acento para pasarela', 5, 'FINALIZADA', 'FOCO_LED',  'ENT-0002'),
    ('LUZ-0004', 'Proyector para charla inaugural', 1, 'PENDIENTE',  'PROYECTOR', 'ENT-0003'),
    ('LUZ-0005', 'Iluminación de fachada del teatro', 4, 'EN_PROCESO', 'FOCO_LED',  'ENT-0003');

INSERT INTO foco_led (codigo, potencia_watts, montaje) VALUES
    ('LUZ-0001', 10,  'REFORZADO'),
    ('LUZ-0003', 250, 'BASICO'),
    ('LUZ-0005', 120, 'BASICO');

INSERT INTO proyector (codigo, resolucion, soporte) VALUES
    ('LUZ-0002', 'FULL_HD', 'TRIPODE'),
    ('LUZ-0004', 'HD',      'MESA');

-- Verificación rápida: el valor calculado debe coincidir con el de la aplicación.
SELECT r.codigo, r.tipo, r.estado, o.nombre AS organizador,
       CASE r.tipo
           WHEN 'FOCO_LED'  THEN r.cantidad_jornadas * f.potencia_watts *
                                 CASE f.montaje WHEN 'REFORZADO' THEN 150 ELSE 50 END
           WHEN 'PROYECTOR' THEN r.cantidad_jornadas *
                                 (CASE p.resolucion WHEN 'FULL_HD' THEN 3500 ELSE 2000 END +
                                  CASE p.soporte    WHEN 'TRIPODE' THEN 500  ELSE 0    END)
       END AS valor_calculado
FROM reserva_iluminacion r
JOIN organizador o        ON o.codigo = r.codigo_organizador
LEFT JOIN foco_led f      ON f.codigo = r.codigo
LEFT JOIN proyector p     ON p.codigo = r.codigo
ORDER BY r.codigo;
