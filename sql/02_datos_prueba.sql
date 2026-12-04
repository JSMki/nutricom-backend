-- NutriCom: datos de prueba. Correr DESPUÉS de nutricom_neon_final.sql, solo en una rama de prueba.
-- Contraseña de todas las cuentas: Prueba123
BEGIN;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

DO $$
BEGIN
IF EXISTS (SELECT 1 FROM usuarios WHERE correo = 'admin@nutricom.test') THEN
  RAISE NOTICE 'Los datos de prueba ya estaban cargados';
  RETURN;
END IF;

-- 1. Cuentas
INSERT INTO usuarios (nombre_usuario, apellido, correo, contrasena_hash, telefono, id_rol)
SELECT v.nombre, v.apellido, v.correo, crypt('Prueba123', gen_salt('bf', 10)), v.tel, r.id_rol
FROM (VALUES
          ('Admin','NutriCom','admin@nutricom.test','2221100001','admin'),
          ('Carlos','Reyes','fruteria@nutricom.test','2221100002','comercio'),
          ('Diana','Flores','abarrotes@nutricom.test','2221100003','comercio'),
          ('Laura','Mendoza','banco@nutricom.test','2221100004','organizacion'),
          ('Pedro','Salas','comedor@nutricom.test','2221100005','organizacion'),
          ('Maria','Lopez','maria@nutricom.test','2221100006','beneficiario'),
          ('Jose','Martinez','jose@nutricom.test','2221100007','beneficiario'),
          ('Ana','Gomez','ana@nutricom.test','2221100008','beneficiario')
     ) AS v(nombre, apellido, correo, tel, rol)
         JOIN roles r ON r.nombre_rol = v.rol;

-- 2. Ubicación
INSERT INTO estados (nombre_estado) VALUES ('Puebla') ON CONFLICT DO NOTHING;
INSERT INTO municipios (id_estado, nombre_municipio)
SELECT id_estado, 'Puebla' FROM estados WHERE nombre_estado = 'Puebla' ON CONFLICT DO NOTHING;
INSERT INTO colonias (id_municipio, nombre_colonia, cp)
SELECT m.id_municipio, v.col, v.cp
FROM (VALUES ('Centro','72000'),('La Paz','72160'),('San Manuel','72570')) v(col, cp)
         JOIN municipios m ON m.nombre_municipio = 'Puebla'
         JOIN estados e ON e.id_estado = m.id_estado AND e.nombre_estado = 'Puebla'
WHERE NOT EXISTS (SELECT 1 FROM colonias c WHERE c.id_municipio = m.id_municipio AND c.nombre_colonia = v.col);

-- 3. Perfiles
INSERT INTO comercios (id_usuario, nombre_comercial, razon_social, tipo_comercio, direccion, colonia)
SELECT u.id_usuario, v.nom, v.razon, v.tipo, v.dir, v.col
FROM (VALUES
          ('fruteria@nutricom.test','Frutería El Sol','Comercializadora El Sol SA de CV','Frutería','Blvd. 5 de Mayo 1402','Centro'),
          ('abarrotes@nutricom.test','Abarrotes La Central','Distribuidora La Central SRL','Abarrotes','Av. Juárez 2510','La Paz')
     ) v(correo, nom, razon, tipo, dir, col) JOIN usuarios u ON u.correo = v.correo;

INSERT INTO organizaciones (id_usuario, nombre_organizacion, tipo_organizacion, responsable, direccion)
SELECT u.id_usuario, v.nom, v.tipo, v.resp, v.dir
FROM (VALUES
          ('banco@nutricom.test','Banco de Alimentos Puebla','Banco de Alimentos','Laura Mendoza','Parque Industrial 12'),
          ('comedor@nutricom.test','Comedor San Juan','Comedor Comunitario','Pedro Salas','Calle 18 Oriente 408')
     ) v(correo, nom, tipo, resp, dir) JOIN usuarios u ON u.correo = v.correo;

INSERT INTO beneficiarios (id_usuario, numero_integrantes, colonia, direccion)
SELECT u.id_usuario, v.n, v.col, v.dir
FROM (VALUES
          ('maria@nutricom.test',4,'Centro','Calle 5 Sur 310'),
          ('jose@nutricom.test',5,'La Paz','Av. Teziutlán Norte 45'),
          ('ana@nutricom.test',3,'San Manuel','Circuito Juan Pablo II 1204')
     ) v(correo, n, col, dir) JOIN usuarios u ON u.correo = v.correo;

-- Beneficiarios sin cuenta, registrados por una organización
INSERT INTO beneficiarios (id_organizacion, nombre, apellido, telefono, numero_integrantes, colonia)
SELECT o.id_organizacion, v.nom, v.ape, v.tel, v.n, 'Centro'
FROM (VALUES ('Luis','Ramírez','2223001004',6),('Sofía','Vargas','2223001005',2)) v(nom, ape, tel, n)
         JOIN organizaciones o ON o.nombre_organizacion = 'Comedor San Juan';

-- 4. Preferencias y alergias
INSERT INTO preferencias_alimentarias (id_beneficiario, id_tipo_preferencia, tipo_preferencia, observaciones)
SELECT b.id_beneficiario, t.id_tipo_preferencia, t.nombre_tipo, v.obs
FROM (VALUES ('maria@nutricom.test','Baja en sodio','Adulto mayor en casa'),
             ('ana@nutricom.test','Vegetariana','Prefiere verduras y legumbres')) v(correo, tipo, obs)
         JOIN usuarios u ON u.correo = v.correo
         JOIN beneficiarios b ON b.id_usuario = u.id_usuario
         JOIN tipos_preferencia t ON t.nombre_tipo = v.tipo;

INSERT INTO beneficiario_alergias (id_alergia, id_beneficiario)
SELECT a.id_alergia, b.id_beneficiario
FROM (VALUES ('maria@nutricom.test','Lactosa'),('jose@nutricom.test','Cacahuate')) v(correo, alergia)
         JOIN usuarios u ON u.correo = v.correo
         JOIN beneficiarios b ON b.id_usuario = u.id_usuario
         JOIN alergias a ON a.nombre_alergia = v.alergia;

-- 5. Alimentos y recetas
INSERT INTO alimentos (id_categoria, id_unidad, nombre_alimento, calorias_porcion, proteinas, carbohidratos, grasas)
SELECT c.id_categoria, m.id_unidad, v.nom, v.cal, v.pro, v.car, v.gra
FROM (VALUES
          ('Legumbres','Kilogramo','Frijol negro',340,21.6,62.4,1.4),
          ('Cereales','Kilogramo','Arroz blanco',365,7.1,80,0.7),
          ('Verduras','Kilogramo','Jitomate saladet',18,0.9,3.9,0.2),
          ('Frutas','Kilogramo','Manzana roja',52,0.3,14,0.2),
          ('Lácteos','Litro','Leche entera',61,3.2,4.8,3.3)
     ) v(cat, uni, nom, cal, pro, car, gra)
         JOIN categorias c ON c.nombre_categoria = v.cat
         JOIN unidades_medida m ON m.nombre_unidad = v.uni
WHERE NOT EXISTS (SELECT 1 FROM alimentos a WHERE a.nombre_alimento = v.nom);

INSERT INTO recetas (nombre_receta, descripcion, tiempo_preparacion, porciones, costo_estimado) VALUES
                                                                                                    ('Arroz con frijoles negros','Platillo económico con proteína vegetal',35,4,45),
                                                                                                    ('Sopa de jitomate','Sopa ligera casera',25,4,30);

INSERT INTO receta_ingredientes (id_receta, id_alimento, cantidad, cantidad_texto)
SELECT r.id_receta, a.id_alimento, v.cant, v.texto
FROM (VALUES
          ('Arroz con frijoles negros','Frijol negro',0.5,NULL),
          ('Arroz con frijoles negros','Arroz blanco',0.5,NULL),
          ('Sopa de jitomate','Jitomate saladet',0.8,NULL),
          ('Sopa de jitomate','Arroz blanco',NULL,'un puñito')
     ) v(receta, alimento, cant, texto)
         JOIN recetas r ON r.nombre_receta = v.receta
         JOIN (SELECT nombre_alimento, MIN(id_alimento) id_alimento FROM alimentos GROUP BY 1) a ON a.nombre_alimento = v.alimento;
END $$;

-- 6. Flujo: donación -> reclamo -> inventario y lote -> solicitud -> entrega
DO $$
DECLARE
r RECORD;
  v_com INT; v_org INT; v_ali INT; v_don INT; v_inv INT; v_lote INT; v_ben INT; v_sol INT;
BEGIN
IF EXISTS (SELECT 1 FROM donaciones WHERE observaciones LIKE '[prueba]%') THEN RETURN; END IF;

FOR r IN SELECT * FROM (VALUES
                            -- comercio, alimento, cantidad, organización, estado reclamo, estado donación, días para caducar
                            ('Abarrotes La Central','Frijol negro',100,'Banco de Alimentos Puebla','aceptado','entregada',180),
                            ('Abarrotes La Central','Arroz blanco',120,'Banco de Alimentos Puebla','aceptado','entregada',200),
                            ('Frutería El Sol','Jitomate saladet',50,'Comedor San Juan','aceptado','entregada',7),
                            ('Frutería El Sol','Manzana roja',60,'Comedor San Juan','solicitado','disponible',12),
                            ('Abarrotes La Central','Leche entera',40,NULL,NULL,'disponible',20)
                       ) t(comercio, alimento, cant, org, reclamo, estado, dias)
    LOOP
SELECT id_comercio INTO v_com FROM comercios WHERE nombre_comercial = r.comercio;
SELECT MIN(id_alimento) INTO v_ali FROM alimentos WHERE nombre_alimento = r.alimento;
SELECT id_organizacion INTO v_org FROM organizaciones WHERE nombre_organizacion = r.org;

INSERT INTO donaciones (id_comercio, cantidad_total, estado, observaciones)
VALUES (v_com, r.cant, r.estado, '[prueba] ' || r.alimento) RETURNING id_donacion INTO v_don;
INSERT INTO detalle_donaciones (id_donacion, id_alimento, cantidad, fecha_caducidad)
VALUES (v_don, v_ali, r.cant, CURRENT_DATE + r.dias);

IF r.reclamo IS NOT NULL THEN
    INSERT INTO reclamos_donaciones (id_donacion, id_organizacion, estado)
    VALUES (v_don, v_org, r.reclamo);
END IF;

  IF r.reclamo = 'aceptado' THEN
    INSERT INTO inventarios (id_organizacion, id_alimento, cantidad_disponible)
    VALUES (v_org, v_ali, r.cant)
    ON CONFLICT (id_organizacion, id_alimento) DO UPDATE
                                                           SET cantidad_disponible = inventarios.cantidad_disponible + EXCLUDED.cantidad_disponible
                                                           RETURNING id_inventario INTO v_inv;
INSERT INTO lotes (id_inventario, numero_lote, cantidad_inicial, cantidad_actual, fecha_recepcion, fecha_caducidad)
VALUES (v_inv, 'PRUEBA-' || v_don, r.cant, r.cant, CURRENT_DATE, CURRENT_DATE + r.dias)
    RETURNING id_lote INTO v_lote;
UPDATE detalle_donaciones SET id_lote = v_lote, fecha_recepcion = CURRENT_DATE WHERE id_donacion = v_don;
END IF;
END LOOP;

FOR r IN SELECT * FROM (VALUES
                            -- correo o nombre, alimento, cantidad, organización, estado solicitud, estado entrega
                            ('maria@nutricom.test','Frijol negro',3,'Banco de Alimentos Puebla','atendida','entregada'),
                            ('jose@nutricom.test','Arroz blanco',4,'Banco de Alimentos Puebla','asignada','pendiente'),
                            ('ana@nutricom.test','Frijol negro',2,'Banco de Alimentos Puebla','pendiente',NULL),
                            ('Luis','Jitomate saladet',2.5,'Comedor San Juan','atendida','entregada')
                       ) t(quien, alimento, cant, org, estado, entrega)
    LOOP
SELECT b.id_beneficiario INTO v_ben FROM beneficiarios b LEFT JOIN usuarios u USING (id_usuario)
WHERE u.correo = r.quien OR (b.id_usuario IS NULL AND b.nombre = r.quien) LIMIT 1;
SELECT MIN(id_alimento) INTO v_ali FROM alimentos WHERE nombre_alimento = r.alimento;
SELECT id_organizacion INTO v_org FROM organizaciones WHERE nombre_organizacion = r.org;

INSERT INTO solicitudes (id_beneficiario, id_organizacion, motivo, numero_integrantes, prioridad, estado)
SELECT v_ben, CASE WHEN r.estado = 'pendiente' THEN NULL ELSE v_org END, '[prueba] Apoyo alimentario', numero_integrantes, 'media', r.estado
FROM beneficiarios WHERE id_beneficiario = v_ben RETURNING id_solicitud INTO v_sol;
INSERT INTO solicitud_alimentos VALUES (v_sol, v_ali, r.cant);

IF r.entrega IS NOT NULL THEN
    INSERT INTO entregas (id_solicitud, id_organizacion, fecha_entrega, estado)
    VALUES (v_sol, v_org, CASE WHEN r.entrega = 'entregada' THEN CURRENT_DATE ELSE CURRENT_DATE + 2 END, r.entrega);
END IF;

  IF r.entrega = 'entregada' THEN
UPDATE inventarios SET cantidad_disponible = cantidad_disponible - r.cant, fecha_actualizacion = now()
WHERE id_organizacion = v_org AND id_alimento = v_ali RETURNING id_inventario INTO v_inv;
UPDATE lotes SET cantidad_actual = cantidad_actual - r.cant
WHERE id_inventario = v_inv AND numero_lote LIKE 'PRUEBA-%';
END IF;
END LOOP;
END $$;
COMMIT;

-- Revisión
SELECT * FROM v_usuarios ORDER BY id_usuario;
SELECT * FROM v_beneficiarios ORDER BY id_beneficiario;
SELECT * FROM v_donaciones ORDER BY id_donacion;
SELECT * FROM v_inventario ORDER BY id_inventario;