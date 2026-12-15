-- ============================================================
-- V3 · Temas y clases grabadas
-- ============================================================
-- Catálogo común: etiqueta clases, retos, correcciones y especialidades.
CREATE TABLE topics (
    code       varchar(30) PRIMARY KEY,          -- FRAMING, LIGHT, ISO...
    name       varchar(60) NOT NULL,
    sort_order smallint    NOT NULL DEFAULT 0
);

CREATE TABLE staff_topics (
    user_id    uuid        NOT NULL REFERENCES staff_profiles (user_id) ON DELETE CASCADE,
    topic_code varchar(30) NOT NULL REFERENCES topics (code),
    PRIMARY KEY (user_id, topic_code)
);

CREATE TABLE lessons (
    id               uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    instructor_id    uuid         NOT NULL REFERENCES users (id),
    title            varchar(160) NOT NULL,
    description      text,
    level            varchar(20)  NOT NULL CHECK (level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    duration_seconds integer      NOT NULL CHECK (duration_seconds > 0),
    video_url        text         NOT NULL,
    thumbnail_url    text,
    premium_only     boolean      NOT NULL DEFAULT false,
    status           varchar(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    published_at     timestamptz,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
);
CREATE TRIGGER lessons_updated_at BEFORE UPDATE ON lessons FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE INDEX idx_lessons_catalog ON lessons (status, level, published_at DESC);
CREATE INDEX idx_lessons_instructor ON lessons (instructor_id);

CREATE TABLE lesson_topics (
    lesson_id  uuid        NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    topic_code varchar(30) NOT NULL REFERENCES topics (code),
    PRIMARY KEY (lesson_id, topic_code)
);
CREATE INDEX idx_lesson_topics_topic ON lesson_topics (topic_code);

CREATE TABLE lesson_chapters (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    lesson_id     uuid         NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    position      smallint     NOT NULL CHECK (position > 0),
    title         varchar(160) NOT NULL,
    start_seconds integer      NOT NULL CHECK (start_seconds >= 0),
    UNIQUE (lesson_id, position)
);

CREATE TABLE lesson_progress (
    user_id          uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    lesson_id        uuid        NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    position_seconds integer     NOT NULL DEFAULT 0 CHECK (position_seconds >= 0),
    completed_at     timestamptz,
    last_watched_at  timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, lesson_id)
);
CREATE INDEX idx_lesson_progress_recent ON lesson_progress (user_id, last_watched_at DESC);

CREATE TABLE lesson_favorites (
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    lesson_id  uuid        NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, lesson_id)
);
