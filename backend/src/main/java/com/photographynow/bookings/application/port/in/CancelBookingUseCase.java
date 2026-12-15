package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import java.util.UUID;

/**
 * Cancela una reserva y devuelve su hueco a libre. La alumna, hasta 24 horas antes del inicio; el profesor y el
 * administrador, cuando quieran. Si estaba pagada, se pide el reembolso; a la otra parte se le avisa.
 */
public interface CancelBookingUseCase {

    BookingView cancel(Actor actor, UUID bookingId);
}
