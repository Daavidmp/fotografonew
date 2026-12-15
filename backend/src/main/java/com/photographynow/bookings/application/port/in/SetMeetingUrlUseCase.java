package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import java.util.UUID;

/** El profesor (o un administrador) fija el enlace https de la videollamada de una reserva pendiente o confirmada. */
public interface SetMeetingUrlUseCase {

    BookingView set(Actor actor, UUID bookingId, String url);
}
