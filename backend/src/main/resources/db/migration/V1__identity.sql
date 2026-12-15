-- ============================================================
-- V1 · Identidad y acceso
-- ============================================================
CREATE EXTENSION IF NOT EXISTS citext;      -- emails sin distinguir mayúsculas
CREATE EXTENSION IF NOT EXISTS btree_gist;  -- exclusión de solapes en reservas (V7)

CREATE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TABLE users (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    email             citext       NOT NULL UNIQUE,
    password_hash     varchar(100),                       -- NULL si solo entra con Google/Apple
    display_name      varchar(80)  NOT NULL,
    avatar_url        text,
    experience_level  varchar(20)  NOT NULL DEFAULT 'BEGINNER'
                      CHECK (experience_level IN ('BEGINNER', 'PRACTICING', 'ADVANCED')),
    locale            varchar(10)  NOT NULL DEFAULT 'es',
    status            varchar(20)  NOT NULL DEFAULT 'ACTIVE'
                      CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DELETED')),
    email_verified_at timestamptz,
    last_login_at     timestamptz,
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now()
);
CREATE TRIGGER users_updated_at BEFORE UPDATE ON users FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Una persona puede ser a la vez corrector e instructor, por eso es una tabla y no una columna.
CREATE TABLE user_roles (
    user_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role    varchar(20) NOT NULL CHECK (role IN ('STUDENT', 'CORRECTOR', 'INSTRUCTOR', 'ADMIN')),
    PRIMARY KEY (user_id, role)
);

CREATE TABLE user_identities (
    id               uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider         varchar(20)  NOT NULL CHECK (provider IN ('GOOGLE', 'APPLE')),
    provider_user_id varchar(255) NOT NULL,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (provider, provider_user_id)
);
CREATE INDEX idx_user_identities_user ON user_identities (user_id);

CREATE TABLE refresh_tokens (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash char(64)    NOT NULL UNIQUE,               -- SHA-256 del token; nunca el token
    user_agent text,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE one_time_tokens (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    varchar(30) NOT NULL CHECK (purpose IN ('PASSWORD_RESET', 'EMAIL_VERIFICATION')),
    token_hash char(64)    NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_one_time_tokens_user ON one_time_tokens (user_id);

-- Perfil público de quien enseña o corrige (pantalla "Profesores").
CREATE TABLE staff_profiles (
    user_id               uuid         PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    headline              varchar(120) NOT NULL,           -- "Profe de fotografía", "Corrector"
    bio                   text,
    accepts_corrections   boolean      NOT NULL DEFAULT false,
    accepts_bookings      boolean      NOT NULL DEFAULT false,
    session_price_cents   integer      CHECK (session_price_cents >= 0),   -- precio aún por definir
    session_minutes       smallint     NOT NULL DEFAULT 30 CHECK (session_minutes > 0),
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz  NOT NULL DEFAULT now()
);
CREATE TRIGGER staff_profiles_updated_at BEFORE UPDATE ON staff_profiles FOR EACH ROW EXECUTE FUNCTION set_updated_at();
