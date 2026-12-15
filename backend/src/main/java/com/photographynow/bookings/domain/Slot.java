package com.photographynow.bookings.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Un hueco de disponibilidad de un profesor. Un hueco {@code BOOKED} que se libera no vuelve a {@code OPEN}:
 * se anula y se crea otro idéntico (la tabla de reservas admite una sola reserva por hueco, ver {@code bookings.slot_id}).
 */
public record Slot(UUID id, UUID staffId, Instant startsAt, Instant endsAt, SlotStatus status) {

    public static final int MIN_MINUTES = 15;
    public static final int MAX_MINUTES = 180;
    public static final int STEP_MINUTES = 5;

    public Slot {
        Objects.requireNonNull(id);
        Objects.requireNonNull(staffId);
        Objects.requireNonNull(startsAt);
        Objects.requireNonNull(endsAt);
        Objects.requireNonNull(status);
    }

    /** Un hueco nuevo y libre. Valida el rango: en el futuro, de 15 a 180 minutos y en múltiplos de 5. */
    public static Slot open(UUID staffId, Instant startsAt, Instant endsAt, Instant now) {
        if (startsAt == null || endsAt == null) {
            throw new InvalidBookingDataException("Un hueco necesita inicio y fin");
        }
        if (!endsAt.isAfter(startsAt)) {
            throw new InvalidBookingDataException("El fin del hueco debe ser posterior al inicio");
        }
        if (!startsAt.isAfter(now)) {
            throw new InvalidBookingDataException("El hueco debe empezar en el futuro");
        }
        long seconds = Duration.between(startsAt, endsAt).toSeconds();
        if (seconds % (STEP_MINUTES * 60L) != 0) {
            throw new InvalidBookingDataException("La duración del hueco debe ser múltiplo de " + STEP_MINUTES + " minutos");
        }
        long minutes = seconds / 60;
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            throw new InvalidBookingDataException("La duración del hueco debe estar entre " + MIN_MINUTES + " y " + MAX_MINUTES + " minutos");
        }
        return new Slot(UUID.randomUUID(), staffId, startsAt, endsAt, SlotStatus.OPEN);
    }
}
