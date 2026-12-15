-- ============================================================
-- V9 · Datos de referencia (los que la app necesita para funcionar)
-- ============================================================
INSERT INTO topics (code, name, sort_order) VALUES
    ('FRAMING',        'Encuadre',        1),
    ('LIGHT',          'Luz',             2),
    ('FOCUS',          'Enfoque',         3),
    ('COLOR',          'Color',           4),
    ('RETOUCH',        'Retoque',         5),
    ('EXPOSURE',       'Exposición',      6),
    ('ISO',            'ISO',             7),
    ('APERTURE',       'Apertura (f/)',   8),
    ('SHUTTER',        'Obturación',      9),
    ('COMPOSITION',    'Composición',    10),
    ('POSTPRODUCTION', 'Postproducción', 11);

-- XP mínimo por nivel (la maqueta muestra 1.280 XP en el nivel 3 y el siguiente en 1.600).
INSERT INTO levels (number, name, min_xp) VALUES
    (1, 'Principiante',    0),
    (2, 'Aprendiz',      300),
    (3, 'Aficionado',    800),
    (4, 'Intermedio',   1600),
    (5, 'Avanzado',     3000),
    (6, 'Experto',      5000);

-- Precios sin definir todavía (NULL). La prueba gratuita de Premium (7 días) es provisional.
INSERT INTO plans (code, name, monthly_correction_quota, ad_free, all_lessons, trial_days) VALUES
    ('FREE',    'Gratis',  1,    false, false, 0),
    ('PREMIUM', 'Premium', NULL, true,  true,  7);

INSERT INTO badges (code, name, description, icon) VALUES
    ('FIRST_PHOTO',    'Primera foto',  'Has subido tu primera foto para corregir', 'camera'),
    ('FRAMING',        'Encuadre',      'Has completado la clase y el reto de encuadre', 'target'),
    ('NATURAL_LIGHT',  'Luz natural',   'Has completado tu primer reto de luz natural', 'sun'),
    ('CINEPHILE',      'Cinéfila',      'Has recreado una imagen de cine', 'film'),
    ('STREAK_7',       'Racha de 7',    'Siete días seguidos practicando', 'flame'),
    ('LEVEL_5',        'Nivel 5',       'Has alcanzado el nivel Avanzado', 'trophy');
