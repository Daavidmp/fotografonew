package com.photographynow.bookings.application.port.out;

import java.util.UUID;

/** Lo que las reservas necesitan del contexto de pagos. */
public interface BookingPaymentsPort {

    /** Crea el pago pendiente de la reserva, en la transacción en curso. Devuelve su id. */
    UUID createPending(UUID studentId, UUID bookingId, int amountCents, String currency);

    /** Pide el reembolso del pago cobrado de la reserva. {@code false} si no había nada que reembolsar. */
    boolean refund(UUID bookingId);
}
