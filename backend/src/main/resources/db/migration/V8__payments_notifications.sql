-- ============================================================
-- V8 · Pagos y notificaciones
-- ============================================================
CREATE TABLE payments (
    id                  uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             uuid        NOT NULL REFERENCES users (id),
    subscription_id     uuid        REFERENCES subscriptions (id),
    booking_id          uuid        REFERENCES bookings (id),
    amount_cents        integer     NOT NULL CHECK (amount_cents >= 0),
    currency            char(3)     NOT NULL DEFAULT 'EUR',
    status              varchar(20) NOT NULL CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED')),
    provider            varchar(20) NOT NULL CHECK (provider IN ('STRIPE', 'APPLE', 'GOOGLE')),
    provider_payment_id varchar(255),
    created_at          timestamptz NOT NULL DEFAULT now(),
    CHECK (num_nonnulls(subscription_id, booking_id) = 1)       -- paga una suscripción o una reserva
);
CREATE UNIQUE INDEX uq_payments_provider ON payments (provider, provider_payment_id) WHERE provider_payment_id IS NOT NULL;
CREATE INDEX idx_payments_user ON payments (user_id, created_at DESC);

CREATE TABLE notifications (
    id         uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       varchar(40)  NOT NULL,         -- CORRECTION_READY, NEW_MESSAGE, BADGE_AWARDED...
    title      varchar(120) NOT NULL,
    body       text,
    data       jsonb        NOT NULL DEFAULT '{}'::jsonb,   -- ids para abrir la pantalla correcta
    read_at    timestamptz,
    created_at timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_unread ON notifications (user_id, created_at DESC) WHERE read_at IS NULL;

CREATE TABLE device_tokens (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    platform   varchar(10) NOT NULL CHECK (platform IN ('IOS', 'ANDROID', 'WEB')),
    token      text        NOT NULL UNIQUE,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_device_tokens_user ON device_tokens (user_id);
