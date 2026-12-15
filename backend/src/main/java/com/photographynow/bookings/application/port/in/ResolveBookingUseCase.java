package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import java.util.UUID;

/** Cierra una sesión ya iniciada: completada o ausencia. Solo el profesor de la reserva o un administrador. */
public interface ResolveBookingUseCase {

    BookingView complete(Actor actor, UUID bookingId);

    BookingView noShow(Actor actor, UUID bookingId);
}
