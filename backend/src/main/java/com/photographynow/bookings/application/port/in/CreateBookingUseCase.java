package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import java.util.UUID;

/** Reservar un hueco. Queda pendiente de pago (15 minutos) con el precio que tiene el perfil en ese momento. */
public interface CreateBookingUseCase {

    BookingView create(Actor actor, Command command);

    record Command(UUID slotId, String note) {
    }
}
