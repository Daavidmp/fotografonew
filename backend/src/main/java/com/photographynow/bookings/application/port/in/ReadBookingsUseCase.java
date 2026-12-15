package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.Paging;
import java.util.List;
import java.util.UUID;

public interface ReadBookingsUseCase {

    /** Las reservas que he hecho como alumna, de la más reciente a la más antigua. */
    List<BookingView> mine(Actor actor, Paging paging);

    /** Las reservas que me han hecho como profesor, con la sesión más lejana primero. Solo el equipo. */
    List<BookingView> teaching(Actor actor, Paging paging);

    /** Solo la alumna, el profesor (o un administrador); para cualquier otra persona, no encontrada. */
    BookingView get(Actor actor, UUID bookingId);
}
