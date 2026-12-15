package com.photographynow.payments.application.port.out;

import java.util.UUID;

/** Lo que pagos necesita del contexto de reservas: darse por cobrada una reserva. */
public interface BookingConfirmationPort {

    /** @return {@code true} si la reserva pasó a confirmada; {@code false} si ya no estaba pendiente de pago */
    boolean confirmPaid(UUID bookingId);
}
