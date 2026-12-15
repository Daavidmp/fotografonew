package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingForbiddenException;
import com.photographynow.bookings.domain.BookingNotFoundException;
import java.util.UUID;

/** Reglas de acceso comunes: quién puede ver una reserva y quién puede gestionarla. */
final class BookingAccess {

    private BookingAccess() {
    }

    /** La reserva si el actor es una de sus partes (o administrador); para cualquier otra persona, no encontrada. */
    static Booking loadAsParty(BookingPort bookings, UUID bookingId, Actor actor) {
        Booking booking = bookings.find(bookingId).orElseThrow(BookingAccess::notFound);
        if (!actor.admin() && !booking.isParty(actor.userId())) {
            throw notFound();
        }
        return booking;
    }

    /** Como {@link #loadAsParty} pero además exige ser el profesor de la reserva (o administrador): la alumna recibe 403. */
    static Booking loadAsTeacher(BookingPort bookings, UUID bookingId, Actor actor) {
        Booking booking = loadAsParty(bookings, bookingId, actor);
        if (!actor.admin() && !booking.staffId().equals(actor.userId())) {
            throw new BookingForbiddenException("Solo el profesor de la reserva puede hacer esto");
        }
        return booking;
    }

    static void requireStaff(Actor actor) {
        if (!actor.staff()) {
            throw new BookingForbiddenException("Esta acción es solo para el equipo");
        }
    }

    private static BookingNotFoundException notFound() {
        return new BookingNotFoundException("Reserva no encontrada");
    }
}
