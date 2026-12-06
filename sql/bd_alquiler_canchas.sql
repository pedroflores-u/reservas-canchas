CREATE EXTENSION IF NOT EXISTS btree_gist;

DROP VIEW  IF EXISTS vw_reserva_detalle;
DROP TABLE IF EXISTS participante_cuota, pago, tarifa, reserva, matricula, semestre, cancha, tipo_cancha, usuario, tipo_usuario CASCADE;
DROP FUNCTION IF EXISTS fn_validar_matricula_reserva();

CREATE TABLE tipo_usuario (
    id_tipo_usuario SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre          VARCHAR(30)  NOT NULL UNIQUE,
    descripcion     VARCHAR(150)
);

CREATE TABLE usuario (
    id_usuario           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_tipo_usuario      SMALLINT     NOT NULL REFERENCES tipo_usuario (id_tipo_usuario),
    codigo_institucional VARCHAR(20)  NOT NULL UNIQUE,
    nombres              VARCHAR(80)  NOT NULL,
    apellidos            VARCHAR(80)  NOT NULL,
    email                VARCHAR(120) NOT NULL UNIQUE,
    password_hash        VARCHAR(255) NOT NULL,
    telefono             VARCHAR(15),
    activo               BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_registro       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_usuario_email CHECK (email LIKE '%_@_%._%')
);

CREATE TABLE semestre (
    id_semestre  SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo       VARCHAR(10) NOT NULL UNIQUE,
    fecha_inicio DATE        NOT NULL,
    fecha_fin    DATE        NOT NULL,
    CONSTRAINT ck_semestre_fechas CHECK (fecha_fin > fecha_inicio),
    CONSTRAINT ex_semestre_sin_cruce EXCLUDE USING gist (
        daterange(fecha_inicio, fecha_fin, '[]') WITH &&
    )
);

CREATE TABLE matricula (
    id_matricula    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_usuario      BIGINT      NOT NULL REFERENCES usuario (id_usuario),
    id_semestre     SMALLINT    NOT NULL REFERENCES semestre (id_semestre),
    fecha_matricula DATE        NOT NULL DEFAULT CURRENT_DATE,
    estado          VARCHAR(10) NOT NULL DEFAULT 'ACTIVA',
    CONSTRAINT uq_matricula        UNIQUE (id_usuario, id_semestre),
    CONSTRAINT ck_matricula_estado CHECK (estado IN ('ACTIVA', 'RETIRADA'))
);

CREATE TABLE tipo_cancha (
    id_tipo_cancha    SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre            VARCHAR(30)   NOT NULL UNIQUE,
    descripcion       VARCHAR(150),
    tarifa_hora       NUMERIC(10,2) NOT NULL,
    participantes_min SMALLINT      NOT NULL,
    participantes_max SMALLINT      NOT NULL,
    CONSTRAINT ck_tipo_cancha_tarifa CHECK (tarifa_hora >= 0),
    CONSTRAINT ck_tipo_cancha_part   CHECK (participantes_min > 0 AND participantes_max >= participantes_min)
);

CREATE TABLE cancha (
    id_cancha      INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_tipo_cancha SMALLINT     NOT NULL REFERENCES tipo_cancha (id_tipo_cancha),
    nombre         VARCHAR(50)  NOT NULL UNIQUE,
    ubicacion      VARCHAR(100),
    estado         VARCHAR(15)  NOT NULL DEFAULT 'DISPONIBLE',
    CONSTRAINT ck_cancha_estado CHECK (estado IN ('DISPONIBLE', 'MANTENIMIENTO', 'INACTIVA'))
);

CREATE TABLE reserva (
    id_reserva     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_usuario     BIGINT        NOT NULL REFERENCES usuario (id_usuario),
    id_cancha      INTEGER       NOT NULL REFERENCES cancha (id_cancha),
    fecha          DATE          NOT NULL,
    hora_inicio    TIME          NOT NULL,
    hora_fin       TIME          NOT NULL,
    monto_total    NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    estado         VARCHAR(15)   NOT NULL DEFAULT 'PENDIENTE',
    observacion    VARCHAR(200),
    fecha_creacion TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_reserva_horas  CHECK (hora_fin > hora_inicio),
    CONSTRAINT ck_reserva_monto  CHECK (monto_total >= 0),
    CONSTRAINT ck_reserva_estado CHECK (estado IN ('PENDIENTE', 'CONFIRMADA', 'CANCELADA', 'FINALIZADA')),
    CONSTRAINT ex_reserva_sin_cruce EXCLUDE USING gist (
        id_cancha WITH =,
        tsrange(fecha + hora_inicio, fecha + hora_fin) WITH &&
    ) WHERE (estado IN ('PENDIENTE', 'CONFIRMADA'))
);

CREATE TABLE participante_cuota (
    id_participante_cuota BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_reserva            BIGINT        NOT NULL REFERENCES reserva (id_reserva) ON DELETE CASCADE,
    id_usuario            BIGINT        NULL REFERENCES usuario (id_usuario),
    nombre_participante   VARCHAR(120)  NOT NULL,
    es_organizador        BOOLEAN       NOT NULL DEFAULT FALSE,
    monto_cuota           NUMERIC(10,2) NOT NULL,
    estado_pago           VARCHAR(15)   NOT NULL DEFAULT 'PENDIENTE',
    fecha_pago            TIMESTAMP     NULL,
    medio_pago            VARCHAR(30)   NULL,
    numero_operacion      VARCHAR(50)   NULL,
    CONSTRAINT ck_cuota_monto  CHECK (monto_cuota >= 0),
    CONSTRAINT ck_cuota_estado CHECK (estado_pago IN ('PENDIENTE', 'PAGADA'))
);

CREATE INDEX ix_reserva_usuario      ON reserva (id_usuario);
CREATE INDEX ix_reserva_cancha_fecha ON reserva (id_cancha, fecha);
CREATE INDEX ix_cuota_reserva        ON participante_cuota (id_reserva);

CREATE FUNCTION fn_validar_matricula_reserva() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_tipo VARCHAR(30);
BEGIN
    SELECT tu.nombre INTO v_tipo
    FROM usuario u
    JOIN tipo_usuario tu ON tu.id_tipo_usuario = u.id_tipo_usuario
    WHERE u.id_usuario = NEW.id_usuario;

    IF v_tipo = 'ALUMNO' AND NOT EXISTS (
        SELECT 1
        FROM matricula m
        JOIN semestre s ON s.id_semestre = m.id_semestre
        WHERE m.id_usuario = NEW.id_usuario
          AND m.estado = 'ACTIVA'
          AND CURRENT_DATE BETWEEN s.fecha_inicio AND s.fecha_fin
    ) THEN
        RAISE EXCEPTION 'El alumno no tiene matrícula activa en el semestre vigente';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_reserva_validar_matricula
BEFORE INSERT OR UPDATE OF id_usuario ON reserva
FOR EACH ROW EXECUTE FUNCTION fn_validar_matricula_reserva();

CREATE VIEW vw_reserva_detalle AS
SELECT r.id_reserva,
       r.fecha,
       r.hora_inicio,
       r.hora_fin,
       r.monto_total,
       c.nombre                         AS cancha,
       tc.nombre                        AS tipo_cancha,
       u.codigo_institucional,
       u.apellidos || ', ' || u.nombres AS usuario,
       tu.nombre                        AS tipo_usuario,
       r.estado
FROM reserva r
JOIN cancha       c  ON c.id_cancha        = r.id_cancha
JOIN tipo_cancha  tc ON tc.id_tipo_cancha  = c.id_tipo_cancha
JOIN usuario      u  ON u.id_usuario       = r.id_usuario
JOIN tipo_usuario tu ON tu.id_tipo_usuario = u.id_tipo_usuario;

INSERT INTO tipo_usuario (nombre, descripcion) VALUES
    ('ALUMNO',        'Estudiante de la institución'),
    ('PROFESOR',      'Docente de la institución'),
    ('ADMINISTRADOR', 'Personal que gestiona canchas, semestres y reservas');

INSERT INTO tipo_cancha (nombre, descripcion, tarifa_hora, participantes_min, participantes_max) VALUES
    ('FUTBOL',    'Cancha de fútbol',  80.00, 10, 14),
    ('BASQUET',   'Cancha de básquet', 50.00,  6, 10),
    ('FRONTON',   'Cancha de frontón', 30.00,  2,  4),
    ('VOLEY',     'Cancha de vóley',   40.00,  6, 12),
    ('PING_PONG', 'Mesa de ping-pong', 15.00,  2,  4);

INSERT INTO cancha (id_tipo_cancha, nombre, ubicacion)
SELECT tc.id_tipo_cancha, v.nombre, v.ubicacion
FROM (VALUES
    (1, 'FUTBOL',    'Fútbol 1',            'Campo deportivo - Zona A'),
    (2, 'FUTBOL',    'Fútbol 2',            'Campo deportivo - Zona A'),
    (3, 'BASQUET',   'Básquet 1',           'Losa deportiva - Zona B'),
    (4, 'VOLEY',     'Vóley 1',             'Losa deportiva - Zona B'),
    (5, 'VOLEY',     'Vóley 2',             'Losa deportiva - Zona B'),
    (6, 'FRONTON',   'Frontón 1',           'Zona C'),
    (7, 'PING_PONG', 'Mesa de ping-pong 1', 'Sala de recreación')
) AS v (orden, tipo, nombre, ubicacion)
JOIN tipo_cancha tc ON tc.nombre = v.tipo
ORDER BY v.orden;

INSERT INTO semestre (codigo, fecha_inicio, fecha_fin) VALUES
    ('2026-1', DATE '2026-03-16', DATE '2026-07-18'),
    ('2026-2', DATE '2026-08-17', DATE '2026-12-19');

INSERT INTO usuario (id_tipo_usuario, codigo_institucional, nombres, apellidos, email, password_hash, telefono)
SELECT tu.id_tipo_usuario, v.codigo, v.nombres, v.apellidos, v.email, v.hash, v.telefono
FROM (VALUES
    (1, 'ALUMNO',        'A2026001', 'Lucía',  'Ramos Quispe',  'lucia.ramos@institucion.edu.pe',    '123456', '987654321'),
    (2, 'ALUMNO',        'A2025014', 'Diego',  'Torres Huamán', 'diego.torres@institucion.edu.pe',   '123456', '955111222'),
    (3, 'PROFESOR',      'P2026001', 'Carlos', 'Mendoza Silva', 'carlos.mendoza@institucion.edu.pe', '123456', '912345678'),
    (4, 'ADMINISTRADOR', 'ADM001',   'Rosa',   'Paredes León',  'rosa.paredes@institucion.edu.pe',   '123456', NULL)
) AS v (orden, tipo, codigo, nombres, apellidos, email, hash, telefono)
JOIN tipo_usuario tu ON tu.nombre = v.tipo
ORDER BY v.orden;

INSERT INTO matricula (id_usuario, id_semestre, fecha_matricula)
SELECT u.id_usuario, s.id_semestre, v.fecha
FROM (VALUES
    ('A2026001', '2026-2', DATE '2026-08-10'),
    ('A2025014', '2026-1', DATE '2026-03-09')
) AS v (codigo_usuario, codigo_semestre, fecha)
JOIN usuario  u ON u.codigo_institucional = v.codigo_usuario
JOIN semestre s ON s.codigo = v.codigo_semestre;