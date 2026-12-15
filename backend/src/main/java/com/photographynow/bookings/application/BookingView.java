package com.photographynow.bookings.application;

import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Una reserva con los datos de las dos personas. {@code paymentId} solo viene al crearla (el pago pendiente).
 * El enlace de la videollamada lo ve el profesor siempre, y la alumna solo cuando la reserva está confirmada.
 */
public record BookingView(UUID id, UUID slotId, BookingStatus status, Instant startsAt, Instant endsAt, int priceCents,
                          String currency, String meetingUrl, String note, Instant createdAt, Instant cancelledAt,
                          PersonRef student, PersonRef teacher, UUID paymentId) {

    public static BookingView of(Booking b, PersonRef student, PersonRef teacher, UUID paymentId, Actor viewer) {
        boolean seesUrl = viewer.admin() || viewer.userId().equals(b.staffId()) || b.status() == BookingStatus.CONFIRMED;
        return new BookingView(b.id(), b.slotId(), b.status(), b.startsAt(), b.endsAt(), b.priceCents(), b.currency(),
                seesUrl ? b.meetingUrl() : null, b.note(), b.createdAt(), b.cancelledAt(), student, teacher, paymentId);
    }
}
