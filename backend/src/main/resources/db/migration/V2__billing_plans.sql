-- ============================================================
-- V2 · Planes y suscripciones
-- ============================================================
CREATE TABLE plans (
    code                       varchar(20) PRIMARY KEY,         -- FREE, PREMIUM
    name                       varchar(60) NOT NULL,
    monthly_price_cents        integer     CHECK (monthly_price_cents >= 0),  -- NULL = precio aún sin definir
    yearly_price_cents         integer     CHECK (yearly_price_cents >= 0),
    currency                   char(3)     NOT NULL DEFAULT 'EUR',
    monthly_correction_quota   integer     CHECK (monthly_correction_quota >= 0),  -- NULL = sin límite
    ad_free                    boolean     NOT NULL DEFAULT false,
    all_lessons                boolean     NOT NULL DEFAULT false,
    trial_days                 smallint    NOT NULL DEFAULT 0 CHECK (trial_days >= 0),
    active                     boolean     NOT NULL DEFAULT true
);

CREATE TABLE subscriptions (
    id                       uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                  uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plan_code                varchar(20)  NOT NULL REFERENCES plans (code),
    status                   varchar(20)  NOT NULL
                             CHECK (status IN ('TRIALING', 'ACTIVE', 'PAST_DUE', 'CANCELLED', 'EXPIRED')),
    billing_interval         varchar(10)  NOT NULL CHECK (billing_interval IN ('MONTH', 'YEAR')),
    trial_ends_at            timestamptz,
    current_period_start     timestamptz  NOT NULL DEFAULT now(),
    current_period_end       timestamptz  NOT NULL,
    cancel_at_period_end     boolean      NOT NULL DEFAULT false,
    provider                 varchar(20)  CHECK (provider IN ('STRIPE', 'APPLE', 'GOOGLE')),
    provider_subscription_id varchar(255),
    created_at               timestamptz  NOT NULL DEFAULT now(),
    CHECK (current_period_end > current_period_start)
);
-- Regla de negocio: como máximo una suscripción vigente por usuario.
CREATE UNIQUE INDEX uq_subscriptions_one_live_per_user ON subscriptions (user_id)
    WHERE status IN ('TRIALING', 'ACTIVE', 'PAST_DUE');
CREATE UNIQUE INDEX uq_subscriptions_provider ON subscriptions (provider, provider_subscription_id)
    WHERE provider_subscription_id IS NOT NULL;
CREATE INDEX idx_subscriptions_user ON subscriptions (user_id);
