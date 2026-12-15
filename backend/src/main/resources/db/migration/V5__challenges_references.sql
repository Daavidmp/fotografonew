-- ============================================================
-- V5 · Retos y zona de referencias
-- ============================================================
CREATE TABLE challenges (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    title             varchar(160) NOT NULL,
    description       text         NOT NULL,
    category          varchar(20)  NOT NULL
                      CHECK (category IN ('PORTRAIT', 'LANDSCAPE', 'STREET', 'NIGHT', 'MACRO', 'FREE')),
    min_level         smallint     NOT NULL DEFAULT 1 CHECK (min_level >= 1),  -- se desbloquea al subir de nivel
    xp_reward         integer      NOT NULL CHECK (xp_reward >= 0),
    estimated_minutes smallint     CHECK (estimated_minutes > 0),
    thumbnail_url     text,
    lesson_id         uuid         REFERENCES lessons (id),      -- clase asociada ("Ver la clase")
    status            varchar(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now()
);
CREATE TRIGGER challenges_updated_at BEFORE UPDATE ON challenges FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_challenges_catalog ON challenges (status, category, min_level);

CREATE TABLE challenge_tips (
    id           uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    challenge_id uuid         NOT NULL REFERENCES challenges (id) ON DELETE CASCADE,
    topic_code   varchar(30)  REFERENCES topics (code),        -- número f, obturación, ISO...
    title        varchar(80)  NOT NULL,
    body         text         NOT NULL,
    position     smallint     NOT NULL CHECK (position > 0),
    UNIQUE (challenge_id, position)
);

CREATE TABLE daily_challenges (
    day          date PRIMARY KEY,
    challenge_id uuid NOT NULL REFERENCES challenges (id)
);

CREATE TABLE challenge_submissions (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    challenge_id  uuid        NOT NULL REFERENCES challenges (id),
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    photo_id      uuid        NOT NULL REFERENCES photos (id),
    correction_id uuid        REFERENCES corrections (id),
    status        varchar(20) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED', 'REVIEWED')),
    xp_awarded    integer     NOT NULL DEFAULT 0 CHECK (xp_awarded >= 0),
    submitted_at  timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_submissions_user      ON challenge_submissions (user_id, submitted_at DESC);
CREATE INDEX idx_submissions_challenge ON challenge_submissions (challenge_id);

-- "references" es palabra reservada en SQL, de ahí el nombre.
CREATE TABLE visual_references (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    title       varchar(160) NOT NULL,
    kind        varchar(20)  NOT NULL CHECK (kind IN ('FILM', 'PAINTING', 'PHOTOGRAPHER')),
    description text,
    image_url   text         NOT NULL,
    difficulty  varchar(20)  NOT NULL CHECK (difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    status      varchar(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    created_at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX idx_visual_references_catalog ON visual_references (status, kind);

-- "Cómo recrearlo": luz, lente, ISO y velocidad, color.
CREATE TABLE reference_guides (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    reference_id uuid        NOT NULL REFERENCES visual_references (id) ON DELETE CASCADE,
    aspect       varchar(20) NOT NULL CHECK (aspect IN ('LIGHT', 'LENS', 'EXPOSURE', 'COLOR', 'COMPOSITION')),
    body         text        NOT NULL,
    position     smallint    NOT NULL CHECK (position > 0),
    UNIQUE (reference_id, position)
);

CREATE TABLE reference_attempts (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    reference_id  uuid        NOT NULL REFERENCES visual_references (id),
    user_id       uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    photo_id      uuid        NOT NULL REFERENCES photos (id),
    correction_id uuid        REFERENCES corrections (id),
    created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_reference_attempts_user ON reference_attempts (user_id, created_at DESC);

CREATE TABLE reference_favorites (
    user_id      uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    reference_id uuid        NOT NULL REFERENCES visual_references (id) ON DELETE CASCADE,
    created_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, reference_id)
);
