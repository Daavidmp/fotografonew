package com.photographynow.bookings.application.port.out;

import java.util.UUID;

/** Avisos a las personas. Nunca lanza: un aviso perdido no debe deshacer una reserva. */
public interface BookingNotificationsPort {

    String CONFIRMED = "BOOKING_CONFIRMED";
    String CANCELLED = "BOOKING_CANCELLED";

    void send(UUID userId, String type, String title, String body, UUID bookingId);
}
