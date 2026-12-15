package com.photographynow.bookings.application.port.in;

import java.util.UUID;

/**
 * Contrato público que usa el contexto de pagos cuando un pago de reserva se da por cobrado.
 * No lanza en los casos normales: devuelve {@code false} en lugar de fallar.
 */
public interface ConfirmBookingUseCase {

    /**
     * Pasa la reserva de PENDING_PAYMENT a CONFIRMED con un UPDATE condicional atómico y avisa a las dos partes.
     *
     * @return {@code true} si la confirmó ahora; {@code false} si ya no estaba pendiente de pago (cancelada por
     * impago, por ejemplo) o no existe: en ese caso quien llama debe reembolsar
     */
    boolean confirmPaid(UUID bookingId);
}
