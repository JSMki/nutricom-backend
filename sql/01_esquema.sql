-- NutriCom: esquema unificado (PostgreSQL / Neon)
-- Base: esquema de Neon + datos de los scripts SQL Server.
-- Sirve en base vacia o sobre las tablas de Neon ya creadas.
BEGIN;

-- ===== 1. Cuentas =====
CREATE TABLE IF NOT EXISTS roles (
                                     id_rol INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     nombre_rol VARCHAR(40) NOT NULL UNIQUE,
    descripcion VARCHAR(150),
    estado VARCHAR(20) NOT NULL DEFAULT 'activo');
CREATE TABLE IF NOT EXISTS usuarios (
                                        id_usuario INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        nombre_usuario VARCHAR(100) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    contrasena_hash VARCHAR(100) NOT NULL,
    telefono VARCHAR(20),
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(20) NOT NULL DEFAULT 'activo',
    id_rol INTEGER NOT NULL REFERENCES roles);
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS apellido VARCHAR(80),
    ADD COLUMN IF NOT EXISTS apellido_materno VARCHAR(80);

-- ===== 2. Ubicacion =====
CREATE TABLE IF NOT EXISTS estados (
                                       id_estado INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                       nombre_estado VARCHAR(50) NOT NULL UNIQUE);
CREATE TABLE IF NOT EXISTS municipios (
                                          id_municipio INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                          id_estado INTEGER NOT NULL REFERENCES estados,
                                          nombre_municipio VARCHAR(80) NOT NULL,
    UNIQUE (id_estado, nombre_municipio));
CREATE TABLE IF NOT EXISTS colonias (
                                        id_colonia INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        id_municipio INTEGER NOT NULL REFERENCES municipios,
                                        nombre_colonia VARCHAR(100) NOT NULL,
    cp VARCHAR(5));

-- ===== 3. Perfiles =====
CREATE TABLE IF NOT EXISTS beneficiarios (
                                             id_beneficiario INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                             id_usuario INTEGER NOT NULL UNIQUE REFERENCES usuarios,
                                             numero_integrantes INTEGER NOT NULL CHECK (numero_integrantes > 0),
    colonia VARCHAR(100), direccion VARCHAR(200));
CREATE TABLE IF NOT EXISTS comercios (
                                         id_comercio INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                         id_usuario INTEGER NOT NULL UNIQUE REFERENCES usuarios,
                                         nombre_comercial VARCHAR(120) NOT NULL,
    razon_social VARCHAR(200), tipo_comercio VARCHAR(100),
    direccion VARCHAR(200), colonia VARCHAR(100));
CREATE TABLE IF NOT EXISTS organizaciones (
                                              id_organizacion INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                              id_usuario INTEGER NOT NULL UNIQUE REFERENCES usuarios,
                                              nombre_organizacion VARCHAR(120) NOT NULL,
    tipo_organizacion VARCHAR(60), responsable VARCHAR(100),
    direccion VARCHAR(200),
    estado VARCHAR(20) NOT NULL DEFAULT 'activo');
ALTER TABLE beneficiarios ADD COLUMN IF NOT EXISTS id_colonia INTEGER REFERENCES colonias,
    ADD COLUMN IF NOT EXISTS calle VARCHAR(100), ADD COLUMN IF NOT EXISTS numero VARCHAR(15);
ALTER TABLE comercios ADD COLUMN IF NOT EXISTS id_colonia INTEGER REFERENCES colonias,
    ADD COLUMN IF NOT EXISTS calle VARCHAR(100), ADD COLUMN IF NOT EXISTS numero VARCHAR(15),
    ADD COLUMN IF NOT EXISTS telefono VARCHAR(20), ADD COLUMN IF NOT EXISTS correo VARCHAR(120);
ALTER TABLE organizaciones ADD COLUMN IF NOT EXISTS id_colonia INTEGER REFERENCES colonias,
    ADD COLUMN IF NOT EXISTS calle VARCHAR(100), ADD COLUMN IF NOT EXISTS numero VARCHAR(15),
    ADD COLUMN IF NOT EXISTS telefono VARCHAR(20), ADD COLUMN IF NOT EXISTS correo VARCHAR(120);

-- ===== 4. Preferencias y alergias =====
CREATE TABLE IF NOT EXISTS tipos_preferencia (
                                                 id_tipo_preferencia INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                                 nombre_tipo VARCHAR(80) NOT NULL UNIQUE, descripcion VARCHAR(255));
CREATE TABLE IF NOT EXISTS preferencias_alimentarias (
                                                         id_preferencia INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                                         id_beneficiario INTEGER NOT NULL REFERENCES beneficiarios,
                                                         tipo_preferencia VARCHAR(80) NOT NULL,
    descripcion VARCHAR(200), observaciones VARCHAR(300));
ALTER TABLE preferencias_alimentarias
    ADD COLUMN IF NOT EXISTS id_tipo_preferencia INTEGER REFERENCES tipos_preferencia;
CREATE TABLE IF NOT EXISTS alergias (
                                        id_alergia INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        nombre_alergia VARCHAR(100) NOT NULL UNIQUE);
CREATE TABLE IF NOT EXISTS beneficiario_alergias (
                                                     id_alergia INTEGER NOT NULL REFERENCES alergias,
                                                     id_beneficiario INTEGER NOT NULL REFERENCES beneficiarios,
                                                     PRIMARY KEY (id_alergia, id_beneficiario));

-- ===== 5. Alimentos y recetas =====
CREATE TABLE IF NOT EXISTS categorias (
                                          id_categoria INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                          nombre_categoria VARCHAR(60) NOT NULL UNIQUE, descripcion VARCHAR(150),
    estado VARCHAR(20) NOT NULL DEFAULT 'activo');
CREATE TABLE IF NOT EXISTS unidades_medida (
                                               id_unidad INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                               nombre_unidad VARCHAR(40) NOT NULL UNIQUE, abreviatura VARCHAR(10) NOT NULL);
CREATE TABLE IF NOT EXISTS alimentos (
                                         id_alimento INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                         id_categoria INTEGER NOT NULL REFERENCES categorias,
                                         id_unidad INTEGER NOT NULL REFERENCES unidades_medida,
                                         nombre_alimento VARCHAR(100) NOT NULL, descripcion VARCHAR(200),
    calorias_porcion NUMERIC(8,2), proteinas NUMERIC(8,2),
    carbohidratos NUMERIC(8,2), grasas NUMERIC(8,2),
    estado VARCHAR(20) NOT NULL DEFAULT 'activo');
CREATE TABLE IF NOT EXISTS recetas (
                                       id_receta INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                       nombre_receta VARCHAR(120) NOT NULL, descripcion VARCHAR(300),
    tiempo_preparacion INTEGER, porciones INTEGER, costo_estimado NUMERIC(10,2));
ALTER TABLE recetas ADD COLUMN IF NOT EXISTS propuesta VARCHAR(500);
CREATE TABLE IF NOT EXISTS receta_ingredientes (
                                                   id_receta INTEGER NOT NULL REFERENCES recetas,
                                                   id_alimento INTEGER NOT NULL REFERENCES alimentos,
                                                   cantidad NUMERIC(10,2) NOT NULL CHECK (cantidad > 0),
    PRIMARY KEY (id_receta, id_alimento));
ALTER TABLE receta_ingredientes ADD COLUMN IF NOT EXISTS id_unidad INTEGER REFERENCES unidades_medida;

-- ===== 6. Inventarios y lotes =====
CREATE TABLE IF NOT EXISTS inventarios (
                                           id_inventario INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                           id_organizacion INTEGER REFERENCES organizaciones,
                                           id_alimento INTEGER NOT NULL REFERENCES alimentos,
                                           cantidad_disponible NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (cantidad_disponible >= 0),
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (id_organizacion, id_alimento));
ALTER TABLE inventarios ALTER COLUMN id_organizacion DROP NOT NULL;
ALTER TABLE inventarios ADD COLUMN IF NOT EXISTS id_comercio INTEGER REFERENCES comercios,
    ADD COLUMN IF NOT EXISTS estado VARCHAR(30) NOT NULL DEFAULT 'disponible';
-- Cada inventario es de una organizacion O de un comercio
ALTER TABLE inventarios DROP CONSTRAINT IF EXISTS ck_inventario_dueno;
ALTER TABLE inventarios ADD CONSTRAINT ck_inventario_dueno
    CHECK (num_nonnulls(id_organizacion, id_comercio) = 1);
CREATE UNIQUE INDEX IF NOT EXISTS uq_inventario_comercio ON inventarios (id_comercio, id_alimento);
CREATE TABLE IF NOT EXISTS lotes (
                                     id_lote INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     id_inventario INTEGER NOT NULL REFERENCES inventarios,
                                     numero_lote VARCHAR(50) NOT NULL,
    cantidad_inicial NUMERIC(10,2) NOT NULL CHECK (cantidad_inicial >= 0),
    cantidad_actual NUMERIC(10,2) NOT NULL CHECK (cantidad_actual >= 0));
ALTER TABLE lotes ADD COLUMN IF NOT EXISTS fecha_recepcion DATE,
    ADD COLUMN IF NOT EXISTS fecha_caducidad DATE,
    ADD COLUMN IF NOT EXISTS fecha_consumo_pref DATE;
CREATE UNIQUE INDEX IF NOT EXISTS uq_lote_inventario ON lotes (id_inventario, numero_lote);

-- ===== 7. Donaciones =====
CREATE TABLE IF NOT EXISTS donaciones (
                                          id_donacion INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                          id_comercio INTEGER NOT NULL REFERENCES comercios,
                                          fecha_donacion DATE NOT NULL DEFAULT CURRENT_DATE,
                                          cantidad_total NUMERIC(10,2),
    estado VARCHAR(30) NOT NULL DEFAULT 'disponible', observaciones VARCHAR(250));
CREATE TABLE IF NOT EXISTS detalle_donaciones (
                                                  id_donacion INTEGER NOT NULL REFERENCES donaciones,
                                                  id_alimento INTEGER NOT NULL REFERENCES alimentos,
                                                  cantidad NUMERIC(10,2) NOT NULL CHECK (cantidad > 0),
    fecha_recepcion DATE, fecha_caducidad DATE, fecha_consumo_pref DATE,
    PRIMARY KEY (id_donacion, id_alimento));
ALTER TABLE detalle_donaciones ADD COLUMN IF NOT EXISTS id_lote INTEGER REFERENCES lotes;
CREATE TABLE IF NOT EXISTS reclamos_donaciones (
                                                   id_reclamo INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                                   id_donacion INTEGER NOT NULL REFERENCES donaciones,
                                                   id_organizacion INTEGER NOT NULL REFERENCES organizaciones,
                                                   fecha_reclamo TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                   estado VARCHAR(20) NOT NULL DEFAULT 'solicitado'
    CHECK (estado IN ('solicitado','aceptado','rechazado','cancelado')),
    observaciones VARCHAR(250),
    UNIQUE (id_donacion, id_organizacion));
CREATE UNIQUE INDEX IF NOT EXISTS uq_reclamo_donacion_aceptado
    ON reclamos_donaciones (id_donacion) WHERE estado = 'aceptado';

-- ===== 8. Solicitudes y entregas =====
CREATE TABLE IF NOT EXISTS solicitudes (
                                           id_solicitud INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                           id_beneficiario INTEGER NOT NULL REFERENCES beneficiarios,
                                           fecha_solicitud DATE NOT NULL DEFAULT CURRENT_DATE,
                                           motivo VARCHAR(250), numero_integrantes INTEGER CHECK (numero_integrantes > 0),
    prioridad VARCHAR(50), estado VARCHAR(30) NOT NULL DEFAULT 'pendiente');
ALTER TABLE solicitudes ADD COLUMN IF NOT EXISTS id_organizacion INTEGER REFERENCES organizaciones;
CREATE TABLE IF NOT EXISTS solicitud_alimentos (
                                                   id_solicitud INTEGER NOT NULL REFERENCES solicitudes,
                                                   id_alimento INTEGER NOT NULL REFERENCES alimentos,
                                                   cantidad NUMERIC(10,2) NOT NULL CHECK (cantidad > 0),
    PRIMARY KEY (id_solicitud, id_alimento));
CREATE TABLE IF NOT EXISTS entregas (
                                        id_entrega INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                        id_solicitud INTEGER NOT NULL UNIQUE REFERENCES solicitudes,
                                        id_organizacion INTEGER NOT NULL REFERENCES organizaciones,
                                        fecha_entrega DATE, responsable VARCHAR(100),
    estado VARCHAR(30) NOT NULL DEFAULT 'pendiente', observaciones VARCHAR(250));

-- ===== 9. Catalogos iniciales =====
INSERT INTO roles (nombre_rol, descripcion) VALUES
                                                ('admin','Administra la plataforma'),('comercio','Cuenta de comercio'),
                                                ('organizacion','Cuenta de organizacion'),('beneficiario','Cuenta de beneficiario')
    ON CONFLICT (nombre_rol) DO NOTHING;
INSERT INTO categorias (nombre_categoria, descripcion) VALUES
                                                           ('Frutas','Frutas frescas'),('Verduras','Verduras y hortalizas'),('Cereales','Cereales y derivados'),
                                                           ('Legumbres','Frijol, lenteja y similares'),('Carnes','Carnes y aves'),
                                                           ('Lácteos','Leche, queso y derivados'),('Enlatados','Conservas')
    ON CONFLICT (nombre_categoria) DO NOTHING;
INSERT INTO unidades_medida (nombre_unidad, abreviatura) VALUES
                                                             ('Kilogramo','kg'),('Gramo','g'),('Litro','l'),('Pieza','pza'),('Lata','lata')
    ON CONFLICT (nombre_unidad) DO NOTHING;

-- ===== 10. Compatibilidad entre los dos frontends =====
DROP VIEW IF EXISTS v_usuarios, v_donaciones, v_inventario, v_beneficiarios;
ALTER TABLE preferencias_alimentarias ALTER COLUMN tipo_preferencia TYPE VARCHAR(80),
ALTER COLUMN observaciones TYPE VARCHAR(300);
ALTER TABLE alergias ALTER COLUMN nombre_alergia TYPE VARCHAR(100);
ALTER TABLE comercios ALTER COLUMN razon_social TYPE VARCHAR(200), ALTER COLUMN tipo_comercio TYPE VARCHAR(100);
ALTER TABLE solicitudes ALTER COLUMN prioridad TYPE VARCHAR(50), ALTER COLUMN estado TYPE VARCHAR(30);
ALTER TABLE donaciones ALTER COLUMN estado TYPE VARCHAR(30);
ALTER TABLE entregas ALTER COLUMN estado TYPE VARCHAR(30);
ALTER TABLE lotes ALTER COLUMN numero_lote TYPE VARCHAR(50);
-- Permite ingredientes como "al gusto"
ALTER TABLE receta_ingredientes ADD COLUMN IF NOT EXISTS cantidad_texto VARCHAR(100);
ALTER TABLE receta_ingredientes ALTER COLUMN cantidad DROP NOT NULL;
ALTER TABLE receta_ingredientes DROP CONSTRAINT IF EXISTS ck_ingrediente_cantidad;
ALTER TABLE receta_ingredientes ADD CONSTRAINT ck_ingrediente_cantidad
    CHECK (cantidad IS NOT NULL OR cantidad_texto IS NOT NULL);

INSERT INTO tipos_preferencia (nombre_tipo) VALUES
                                                ('Vegetariana'),('Baja en sodio'),('Sin azúcar añadida'),('Alta en proteína'),('Dieta blanda')
    ON CONFLICT (nombre_tipo) DO NOTHING;
INSERT INTO alergias (nombre_alergia) VALUES ('Lactosa'),('Gluten'),('Cacahuate'),('Mariscos'),('Huevo')
    ON CONFLICT (nombre_alergia) DO NOTHING;

-- ===== 11. Vistas para el backend =====
CREATE OR REPLACE VIEW v_usuarios AS
SELECT u.id_usuario, u.nombre_usuario, u.apellido, u.apellido_materno, u.correo, u.telefono, u.estado,
       r.nombre_rol, b.id_beneficiario, c.id_comercio, o.id_organizacion
FROM usuarios u JOIN roles r USING (id_rol)
                LEFT JOIN beneficiarios b USING (id_usuario)
                LEFT JOIN comercios c USING (id_usuario)
                LEFT JOIN organizaciones o USING (id_usuario);

CREATE OR REPLACE VIEW v_donaciones AS
SELECT d.id_donacion, d.id_comercio, c.nombre_comercial, d.fecha_donacion, d.estado,
       d.cantidad_total, d.observaciones, r.id_organizacion, o.nombre_organizacion
FROM donaciones d JOIN comercios c USING (id_comercio)
                  LEFT JOIN reclamos_donaciones r ON r.id_donacion = d.id_donacion AND r.estado = 'aceptado'
                  LEFT JOIN organizaciones o ON o.id_organizacion = r.id_organizacion;

-- El stock se calcula desde los lotes
CREATE OR REPLACE VIEW v_inventario AS
SELECT i.id_inventario, i.id_organizacion, i.id_comercio, a.id_alimento, a.nombre_alimento,
       um.abreviatura AS unidad, COALESCE(SUM(l.cantidad_actual),0) AS stock,
       MIN(l.fecha_caducidad) FILTER (WHERE l.cantidad_actual > 0) AS proxima_caducidad
FROM inventarios i JOIN alimentos a USING (id_alimento) JOIN unidades_medida um USING (id_unidad)
                   LEFT JOIN lotes l USING (id_inventario)
GROUP BY i.id_inventario, a.id_alimento, um.abreviatura;

-- ===== 12. Beneficiarios sin cuenta =====
-- Beneficiarios que registra una organización (sin cuenta propia)
ALTER TABLE beneficiarios ALTER COLUMN id_usuario DROP NOT NULL;
ALTER TABLE beneficiarios
    ADD COLUMN IF NOT EXISTS nombre VARCHAR(100),
    ADD COLUMN IF NOT EXISTS apellido VARCHAR(80),
    ADD COLUMN IF NOT EXISTS apellido_materno VARCHAR(80),
    ADD COLUMN IF NOT EXISTS telefono VARCHAR(20),
    ADD COLUMN IF NOT EXISTS correo VARCHAR(120),
    ADD COLUMN IF NOT EXISTS id_organizacion INTEGER REFERENCES organizaciones;
-- O tiene cuenta, o lo registró una organización con su nombre
ALTER TABLE beneficiarios DROP CONSTRAINT IF EXISTS ck_beneficiario_origen;
ALTER TABLE beneficiarios ADD CONSTRAINT ck_beneficiario_origen
    CHECK (id_usuario IS NOT NULL OR (id_organizacion IS NOT NULL AND nombre IS NOT NULL));

CREATE OR REPLACE VIEW v_beneficiarios AS
SELECT b.id_beneficiario, b.id_usuario,
       COALESCE(u.nombre_usuario, b.nombre) AS nombre,
       COALESCE(u.apellido, b.apellido) AS apellido,
       COALESCE(u.apellido_materno, b.apellido_materno) AS apellido_materno,
       COALESCE(u.telefono, b.telefono) AS telefono,
       COALESCE(u.correo, b.correo) AS correo,
       b.numero_integrantes, b.id_colonia, b.colonia, b.calle, b.numero, b.direccion,
       b.id_organizacion
FROM beneficiarios b LEFT JOIN usuarios u USING (id_usuario);

COMMIT;