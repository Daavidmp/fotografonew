-- ============================================================
-- V6 · Progreso: XP, niveles, insignias y racha
-- ============================================================
CREATE TABLE levels (
    number  smallint    PRIMARY KEY CHECK (number >= 1),
    name    varchar(60) NOT NULL,
    min_xp  integer     NOT NULL UNIQUE CHECK (min_xp >= 0)
);

-- Libro de movimientos: el XP no se guarda en el usuario, se suma.
-- Así cada punto tiene origen y no se pierde ni duplica.
CREATE TABLE xp_events (
    id          bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    amount      integer     NOT NULL CHECK (amount <> 0),
    source_type varchar(20) NOT NULL CHECK (source_type IN ('LESSON', 'CHALLENGE', 'CORRECTION', 'REFERENCE', 'BADGE', 'STREAK')),
    source_id   uuid        NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_id, source_type, source_id)       -- idempotencia: un mismo logro no suma dos veces
);
CREATE INDEX idx_xp_events_user ON xp_events (user_id, created_at DESC);

CREATE TABLE badges (
    code        varchar(40)  PRIMARY KEY,
    name        varchar(60)  NOT NULL,
    description text         NOT NULL,
    icon        varchar(30)  NOT NULL
);

CREATE TABLE user_badges (
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    badge_code varchar(40) NOT NULL REFERENCES badges (code),
    awarded_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, badge_code)
);

-- Un registro por día con actividad: de aquí sale la racha.
CREATE TABLE activity_days (
    user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    day     date NOT NULL,
    PRIMARY KEY (user_id, day)
);

CREATE VIEW user_progress AS
SELECT u.id                                   AS user_id,
       COALESCE(SUM(x.amount), 0)::integer    AS total_xp,
       (SELECT MAX(l.number) FROM levels l WHERE l.min_xp <= COALESCE(SUM(x.amount), 0)) AS level_number
FROM users u
LEFT JOIN xp_events x ON x.user_id = u.id
GROUP BY u.id;
