-- ============================================================
-- V4 · Fotos, correcciones en directo y chat
-- ============================================================
CREATE TABLE photos (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id      uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    storage_key   text         NOT NULL UNIQUE,         -- clave en el almacén de objetos (S3, etc.)
    content_type  varchar(60)  NOT NULL,
    size_bytes    bigint       NOT NULL CHECK (size_bytes > 0),
    width         integer      CHECK (width > 0),
    height        integer      CHECK (height > 0),
    exif          jsonb,                                -- focal, apertura, ISO, velocidad
    created_at    timestamptz  NOT NULL DEFAULT now(),
    deleted_at    timestamptz
);
CREATE INDEX idx_photos_owner ON photos (owner_id, created_at DESC) WHERE deleted_at IS NULL;

CREATE TABLE corrections (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    photo_id      uuid         NOT NULL REFERENCES photos (id),
    student_id    uuid         NOT NULL REFERENCES users (id),
    corrector_id  uuid         REFERENCES users (id),   -- NULL hasta que alguien la acepta
    status        varchar(20)  NOT NULL DEFAULT 'REQUESTED'
                  CHECK (status IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    student_note  text,
    origin        varchar(20)  NOT NULL DEFAULT 'FREE' CHECK (origin IN ('FREE', 'CHALLENGE', 'REFERENCE')),
    -- Recorte sugerido por el corrector (porcentajes sobre la foto).
    crop_x        numeric(5,2) CHECK (crop_x BETWEEN 0 AND 100),
    crop_y        numeric(5,2) CHECK (crop_y BETWEEN 0 AND 100),
    crop_width    numeric(5,2) CHECK (crop_width BETWEEN 0 AND 100),
    crop_height   numeric(5,2) CHECK (crop_height BETWEEN 0 AND 100),
    rating        smallint     CHECK (rating BETWEEN 1 AND 5),
    requested_at  timestamptz  NOT NULL DEFAULT now(),
    accepted_at   timestamptz,
    completed_at  timestamptz,
    CHECK (corrector_id IS NULL OR corrector_id <> student_id),
    CHECK (status = 'REQUESTED' OR status = 'CANCELLED' OR corrector_id IS NOT NULL),
    CHECK (status <> 'COMPLETED' OR completed_at IS NOT NULL),
    CHECK ((crop_x IS NULL) = (crop_y IS NULL) AND (crop_y IS NULL) = (crop_width IS NULL) AND (crop_width IS NULL) = (crop_height IS NULL))
);
CREATE INDEX idx_corrections_student   ON corrections (student_id, requested_at DESC);
CREATE INDEX idx_corrections_corrector ON corrections (corrector_id, status);
CREATE INDEX idx_corrections_queue     ON corrections (requested_at) WHERE status = 'REQUESTED';
CREATE INDEX idx_corrections_photo     ON corrections (photo_id);

CREATE TABLE correction_topics (
    correction_id uuid        NOT NULL REFERENCES corrections (id) ON DELETE CASCADE,
    topic_code    varchar(30) NOT NULL REFERENCES topics (code),
    PRIMARY KEY (correction_id, topic_code)
);

-- Puntos que el alumno marca tocando la foto (máximo 3).
CREATE TABLE correction_marks (
    correction_id uuid         NOT NULL REFERENCES corrections (id) ON DELETE CASCADE,
    number        smallint     NOT NULL CHECK (number BETWEEN 1 AND 3),
    x_percent     numeric(5,2) NOT NULL CHECK (x_percent BETWEEN 0 AND 100),
    y_percent     numeric(5,2) NOT NULL CHECK (y_percent BETWEEN 0 AND 100),
    PRIMARY KEY (correction_id, number)
);

-- Sugerencias del corrector ("Mueve el encuadre a la derecha").
CREATE TABLE correction_suggestions (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    correction_id uuid         NOT NULL REFERENCES corrections (id) ON DELETE CASCADE,
    position      smallint     NOT NULL CHECK (position > 0),
    title         varchar(160) NOT NULL,
    detail        text,
    x_percent     numeric(5,2) CHECK (x_percent BETWEEN 0 AND 100),
    y_percent     numeric(5,2) CHECK (y_percent BETWEEN 0 AND 100),
    UNIQUE (correction_id, position),
    CHECK ((x_percent IS NULL) = (y_percent IS NULL))
);

CREATE TABLE conversations (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    kind          varchar(20) NOT NULL CHECK (kind IN ('CORRECTION', 'DIRECT')),
    correction_id uuid        UNIQUE REFERENCES corrections (id) ON DELETE CASCADE,
    created_at    timestamptz NOT NULL DEFAULT now(),
    CHECK ((kind = 'CORRECTION') = (correction_id IS NOT NULL))
);

CREATE TABLE conversation_participants (
    conversation_id uuid        NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    user_id         uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    last_read_at    timestamptz,
    PRIMARY KEY (conversation_id, user_id)
);
CREATE INDEX idx_participants_user ON conversation_participants (user_id);

CREATE TABLE messages (
    id              uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id uuid        NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sender_id       uuid        NOT NULL REFERENCES users (id),
    kind            varchar(20) NOT NULL DEFAULT 'TEXT' CHECK (kind IN ('TEXT', 'LESSON', 'IMAGE')),
    body            text,
    lesson_id       uuid        REFERENCES lessons (id),   -- "te recomiendo esta clase"
    photo_id        uuid        REFERENCES photos (id),
    created_at      timestamptz NOT NULL DEFAULT now(),
    CHECK (kind <> 'TEXT'   OR body IS NOT NULL),
    CHECK (kind <> 'LESSON' OR lesson_id IS NOT NULL),
    CHECK (kind <> 'IMAGE'  OR photo_id IS NOT NULL)
);
CREATE INDEX idx_messages_conversation ON messages (conversation_id, created_at);
