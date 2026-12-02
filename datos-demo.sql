-- Datos de DEMOSTRACION (inventados) para la exposicion: lecturas de los cultivos de "juanticona".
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
