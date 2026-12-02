-- Datos de DEMOSTRACION (inventados) para la exposicion: agricultores, zonas, cultivos, lecturas y alertas.
SET client_encoding = 'UTF8';
-- Se puede ejecutar varias veces: no repite filas ni toca las existentes.
-- La ultima lectura de cada cultivo es "Esperar" para que las acciones en vivo no salgan como repetidas.
--   docker cp datos-demo.sql agrosavia-postgres-db:/tmp/demo.sql
--   docker exec agrosavia-postgres-db psql -U postgres -d agrosavia_db -f /tmp/demo.sql
INSERT INTO recomendaciones (cultivo_id, tipo_cultivo, fase_cultivo, temperatura, humedad_ambiental, humedad_suelo,
                             accion_sugerida, recomendacion, ejecutada, accion_repetida, estado, justificacion, fecha)
SELECT c.id, c.tipo, c.fase, d.temp, d.hum, d.suelo, d.accion,
       'ACCION: ' || d.accion || E'\nMOTIVO: ' || d.motivo,
       d.estado = 'EJECUTADA', false, d.estado, d.justificacion, d.fecha::timestamp
FROM (VALUES
  ('Papa',         '2026-11-24 14:10', 19.5, 58, 52, 'Esperar',          'EJECUTADA', NULL, 'Temperatura y humedad dentro del rango óptimo.'),
  ('Cebolla Roja', '2026-11-25 13:40', 22.0, 55, 44, 'Esperar',          'EJECUTADA', NULL, 'El suelo conserva humedad suficiente.'),
  ('Páprika',      '2026-11-26 15:05', 26.5, 40, 33, 'Regar',            'EJECUTADA', NULL, 'La humedad del suelo (33 %) está bajo el mínimo seguro de 45 %.'),
  ('Papa',         '2026-11-27 12:30', 21.0, 84, 58, 'Ventilar',         'EJECUTADA', NULL, 'La humedad ambiental de 84 % favorece la aparición de hongos.'),
  ('Cebolla Roja', '2026-11-28 16:20', 24.0, 48, 36, 'Regar',            'RECHAZADA', 'No tengo agua suficiente', 'La humedad del suelo (36 %) está bajo el mínimo seguro de 45 %.'),
  ('Páprika',      '2026-11-29 18:15', 36.2, 28, 47, 'Proteger del Sol', 'EJECUTADA', NULL, 'La temperatura de 36.2 °C supera el límite de tolerancia.'),
  ('Cebolla Roja', '2026-11-30 13:00', 23.5, 60, 55, 'Esperar',          'EJECUTADA', NULL, 'Condiciones favorables para el cultivo.'),
  ('Páprika',      '2026-12-01 15:30', 25.0, 52, 53, 'Esperar',          'EJECUTADA', NULL, 'Condiciones favorables para el cultivo.'),
  ('Papa',         '2026-12-01 20:00', 21.6, 63, 56, 'Esperar',          'EJECUTADA', NULL, 'El riego recuperó la humedad del suelo.')
) AS d(cultivo, fecha, temp, hum, suelo, accion, estado, justificacion, motivo)
JOIN cultivos c ON c.usuario = 'juanticona' AND c.nombre = d.cultivo
WHERE NOT EXISTS (SELECT 1 FROM recomendaciones r WHERE r.cultivo_id = c.id AND r.fecha = d.fecha::timestamp);

-- Agricultores INVENTADOS para llenar las 8 provincias. Su clave es un hash aleatorio: nadie puede entrar con ellos.
INSERT INTO usuarios (username, nombre, apellido, dni, celular, correo, rol, activo, password)
SELECT d.username, d.nombre, d.apellido, d.dni, d.celular, d.username || '@ejemplo.test', 'USER', true,
       'PBKDF2$120000$' || encode(decode(md5(random()::text), 'hex'), 'base64') || '$'
                        || encode(decode(md5(random()::text), 'hex'), 'base64')
FROM (VALUES
  ('demolucia',  'Lucía',  'Quispe (demo)',  '00000001', '900000001'),
  ('demopedro',  'Pedro',  'Huanca (demo)',  '00000002', '900000002'),
  ('demoelena',  'Elena',  'Flores (demo)',  '00000003', '900000003'),
  ('demomario',  'Mario',  'Choque (demo)',  '00000004', '900000004'),
  ('demosonia',  'Sonia',  'Apaza (demo)',   '00000005', '900000005'),
  ('demovictor', 'Víctor', 'Condori (demo)', '00000006', '900000006'),
  ('demonelly',  'Nelly',  'Cáceres (demo)', '00000007', '900000007'),
  ('demoraul',   'Raúl',   'Taco (demo)',    '00000008', '900000008')
) AS d(username, nombre, apellido, dni, celular)
WHERE NOT EXISTS (SELECT 1 FROM usuarios u WHERE u.username = d.username);

INSERT INTO zonas (usuario, provincia, departamento, latitud, longitud)
SELECT d.usuario, d.provincia, 'Arequipa', d.lat, d.lon
FROM (VALUES
  ('rosamamani',  'Islay',      -17.0219, -72.0147),
  ('carlosccama', 'La Unión',   -15.2000, -72.9000),
  ('demolucia',   'Camaná',     -16.6239, -72.7111),
  ('demopedro',   'Camaná',     -16.6239, -72.7111),
  ('demoelena',   'Caravelí',   -15.7725, -73.3653),
  ('demomario',   'Castilla',   -15.7194, -72.4842),
  ('demosonia',   'Castilla',   -15.7194, -72.4842),
  ('demovictor',  'Condesuyos', -15.8200, -72.9000),
  ('demonelly',   'Arequipa',   -16.4090, -71.5375),
  ('demoraul',    'Caylloma',   -15.6378, -71.6025)
) AS d(usuario, provincia, lat, lon)
JOIN usuarios u ON u.username = d.usuario
WHERE NOT EXISTS (SELECT 1 FROM zonas z WHERE z.usuario = d.usuario AND z.provincia = d.provincia);

-- k fija la hora de las lecturas de cada cultivo, para que el archivo se pueda repetir sin duplicar.
CREATE TEMP TABLE demo_cultivos AS
SELECT * FROM (VALUES
  (1,  'rosamamani',  'Arroz',                 'Cereal',             'Floración'),
  (2,  'rosamamani',  'Alfalfa',               'Legumbre',           'Crecimiento'),
  (3,  'carlosccama', 'Quinua',                'Cereal',             'Floración'),
  (4,  'carlosccama', 'Habas',                 'Legumbre',           'Crecimiento'),
  (5,  'demolucia',   'Arroz',                 'Cereal',             'Crecimiento'),
  (6,  'demolucia',   'Maíz Choclo',           'Cereal',             'Floración'),
  (7,  'demopedro',   'Zapallo',               'Hortaliza de Fruto', 'Fructificación'),
  (8,  'demoelena',   'Olivo / Aceituna',      'Fruta de Árbol',     'Fructificación'),
  (9,  'demoelena',   'Uva Quebranta / Pisco', 'Fruta de Árbol',     'Floración'),
  (10, 'demomario',   'Páprika',               'Hortaliza de Fruto', 'Floración'),
  (11, 'demomario',   'Cebolla Roja',          'Hortaliza de Raíz',  'Maduración'),
  (12, 'demosonia',   'Palta Hass',            'Fruta de Árbol',     'Fructificación'),
  (13, 'demovictor',  'Alcachofa',             'Hortaliza de Hoja',  'Crecimiento'),
  (14, 'demovictor',  'Papa',                  'Tubérculo',          'Maduración'),
  (15, 'demonelly',   'Tomate',                'Hortaliza de Fruto', 'Fructificación'),
  (16, 'demonelly',   'Zanahoria',             'Hortaliza de Raíz',  'Crecimiento'),
  (17, 'demoraul',    'Quinua',                'Cereal',             'Cosecha')
) AS d(k, usuario, nombre, tipo, fase);

INSERT INTO cultivos (usuario, nombre, tipo, fase)
SELECT d.usuario, d.nombre, d.tipo, d.fase
FROM demo_cultivos d
JOIN usuarios u ON u.username = d.usuario
WHERE NOT EXISTS (SELECT 1 FROM cultivos c WHERE c.usuario = d.usuario AND c.nombre = d.nombre)
ORDER BY d.k;

INSERT INTO recomendaciones (cultivo_id, tipo_cultivo, fase_cultivo, temperatura, humedad_ambiental, humedad_suelo,
                             accion_sugerida, recomendacion, ejecutada, accion_repetida, estado, justificacion, fecha)
SELECT c.id, c.tipo, c.fase, p.temp + d.k % 3, p.hum + d.k % 4, p.suelo + d.k % 5, p.accion,
       'ACCION: ' || p.accion || E'\nMOTIVO: ' || p.motivo,
       p.estado = 'EJECUTADA', false, p.estado, p.justificacion, p.fecha::timestamp + d.k * interval '7 minutes'
FROM demo_cultivos d
JOIN cultivos c ON c.usuario = d.usuario AND c.nombre = d.nombre
CROSS JOIN (VALUES
  (1, '2026-11-05 13:00', 20.5, 56, 52, 'Esperar',          'EJECUTADA', NULL, 'Condiciones favorables para el cultivo.'),
  (2, '2026-11-10 12:00', 24.0, 45, 30, 'Regar',            'EJECUTADA', NULL, 'La humedad del suelo está bajo el mínimo seguro de 45 %.'),
  (3, '2026-11-14 14:00', 19.0, 84, 58, 'Ventilar',         'EJECUTADA', NULL, 'La humedad ambiental alta favorece la aparición de hongos.'),
  (4, '2026-11-18 16:00', 25.5, 42, 32, 'Regar',            'RECHAZADA', 'No tengo agua suficiente', 'La humedad del suelo está bajo el mínimo seguro de 45 %.'),
  (5, '2026-11-22 18:00', 36.0, 27, 47, 'Proteger del Sol', 'EJECUTADA', NULL, 'La temperatura supera el límite de tolerancia.'),
  (6, '2026-11-27 13:00', 18.5, 83, 60, 'Ventilar',         'RECHAZADA', 'No tengo tiempo para realizar la acción', 'La humedad ambiental alta favorece la aparición de hongos.'),
  (7, '2026-12-01 07:00', 23.0, 50, 33, 'Regar',            'EJECUTADA', NULL, 'La humedad del suelo está bajo el mínimo seguro de 45 %.'),
  (8, '2026-12-01 09:00', 26.0, 81, 55, 'Ventilar',         'RECHAZADA', 'El cultivo no lo necesita en este momento', 'La humedad ambiental alta favorece la aparición de hongos.'),
  (9, '2026-12-01 15:00', 22.0, 58, 54, 'Esperar',          'EJECUTADA', NULL, 'Condiciones favorables para el cultivo.')
) AS p(t, fecha, temp, hum, suelo, accion, estado, justificacion, motivo)
WHERE (p.t = 9 OR (d.k + p.t) % 3 <> 0)
  AND NOT EXISTS (SELECT 1 FROM recomendaciones r WHERE r.cultivo_id = c.id
                  AND r.fecha = p.fecha::timestamp + d.k * interval '7 minutes');

INSERT INTO alertas_globales (accion, departamento, provincia, mensaje, motivo, fecha)
SELECT d.accion, 'Arequipa', d.provincia, d.mensaje, d.motivo, d.fecha::timestamp
FROM (VALUES
  ('Regar',    'Todos',      'Semana seca en toda la región, riega temprano',   'Sequía regional',         '2026-11-06 11:00'),
  ('Ventilar', 'Camaná',     'Humedad alta en el valle, ventila tus cultivos',  'Riesgo de hongos',        '2026-11-12 11:20'),
  ('Tapar',    'Caylloma',   'Helada en zonas altas, cubre tus cultivos',       'Helada prevista',         '2026-11-15 21:00'),
  ('Regar',    'Castilla',   'Bajó el caudal en Majes, riega por turnos',       'Corte de agua',           '2026-11-20 12:10'),
  ('Tapar',    'La Unión',   'Granizada prevista en Cotahuasi',                 'Granizo',                 '2026-11-24 20:30'),
  ('Regar',    'Todos',      'Ola de calor en la región, riega antes de las 8', 'Ola de calor',            '2026-12-01 06:30'),
  ('Ventilar', 'Islay',      'Neblina en el Valle de Tambo, ventila',           'Riesgo de hongos',        '2026-12-01 06:50'),
  ('Tapar',    'Condesuyos', 'Vientos fuertes esta tarde, cubre tus cultivos',  'Vientos fuertes',         '2026-12-01 07:10'),
  ('Ventilar', 'Arequipa',   'Humedad alta en la campiña, ventila',             'Riesgo de hongos',        '2026-12-01 07:30'),
  ('Tapar',    'Todos',      'Baja de temperatura esta noche',                  'Descenso de temperatura', '2026-12-01 07:50')
) AS d(accion, provincia, mensaje, motivo, fecha)
WHERE NOT EXISTS (SELECT 1 FROM alertas_globales a WHERE a.mensaje = d.mensaje AND a.fecha = d.fecha::timestamp);

-- Respuestas a esas alertas. Nadie queda PENDIENTE, porque un pendiente vence en 1 minuto.
INSERT INTO alerta_respuestas (alerta_id, usuario, provincia, estado, leida, justificacion, fecha_limite, fecha_respuesta)
SELECT x.alerta_id, x.usuario, x.provincia, x.estado, true,
       CASE x.estado
         WHEN 'RECHAZADA' THEN (ARRAY['No tengo agua suficiente', 'No tengo tiempo para realizar la acción',
                                      'El cultivo no lo necesita en este momento',
                                      'Las condiciones climáticas no son favorables'])[1 + x.n / 4 % 4]
         WHEN 'AUTOMATICA' THEN 'Sin respuesta en 1 minuto: ejecutada automaticamente.'
       END,
       x.fecha + interval '1 minute',
       x.fecha + CASE x.estado WHEN 'AUTOMATICA' THEN interval '65 seconds' ELSE interval '35 seconds' END
FROM (
  SELECT s.*, (ARRAY['ACEPTADA', 'RECHAZADA', 'ACEPTADA', 'AUTOMATICA'])[1 + s.n % 4] AS estado
  FROM (
    SELECT a.id AS alerta_id, a.fecha, u.username AS usuario, z1.provincia,
           (row_number() OVER (ORDER BY a.fecha, a.id, u.username))::int AS n
    FROM alertas_globales a
    JOIN usuarios u ON u.rol = 'USER'
    JOIN LATERAL (SELECT z.provincia FROM zonas z WHERE z.usuario = u.username ORDER BY z.id LIMIT 1) z1 ON true
    WHERE a.fecha < '2026-12-02'
      AND (a.provincia = 'Todos'
           OR EXISTS (SELECT 1 FROM zonas z WHERE z.usuario = u.username AND z.provincia = a.provincia))
  ) s
) x
WHERE NOT EXISTS (SELECT 1 FROM alerta_respuestas r WHERE r.alerta_id = x.alerta_id AND r.usuario = x.usuario);
