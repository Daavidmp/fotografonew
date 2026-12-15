-- ============================================================
-- V7 · Disponibilidad y reservas de videollamada
-- ============================================================
CREATE TABLE availability_slots (
    id        uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    staff_id  uuid        NOT NULL REFERENCES staff_profiles (user_id) ON DELETE CASCADE,
    starts_at timestamptz NOT NULL,
    ends_at   timestamptz NOT NULL,
    status    varchar(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'BOOKED', 'CANCELLED')),
    CHECK (ends_at > starts_at),
    -- Un profe no puede tener dos huecos que se solapen.
    CONSTRAINT no_overlapping_slots EXCLUDE USING gist (
        staff_id WITH =, tstzrange(starts_at, ends_at) WITH &&
    ) WHERE (status <> 'CANCELLED')
);
CREATE INDEX idx_slots_open ON availability_slots (staff_id, starts_at) WHERE status = 'OPEN';

CREATE TABLE bookings (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id      uuid        NOT NULL UNIQUE REFERENCES availability_slots (id),  -- un hueco, una reserva
    student_id   uuid        NOT NULL REFERENCES users (id),
    status       varchar(20) NOT NULL DEFAULT 'PENDING_PAYMENT'
                 CHECK (status IN ('PENDING_PAYMENT', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    price_cents  integer     NOT NULL CHECK (price_cents >= 0),
    currency     char(3)     NOT NULL DEFAULT 'EUR',
    meeting_url  text,
    student_note text,
    created_at   timestamptz NOT NULL DEFAULT now(),
    cancelled_at timestamptz
);
CREATE INDEX idx_bookings_student ON bookings (student_id, created_at DESC);
