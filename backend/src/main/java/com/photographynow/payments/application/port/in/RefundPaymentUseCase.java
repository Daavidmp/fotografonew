package com.photographynow.payments.application.port.in;

import java.util.UUID;

/**
 * Contrato público: reembolsa pagos cobrados. No lanza. Por ahora solo se anota el cambio de estado; cuando haya
 * pasarela real, aquí se pedirá el reembolso al proveedor.
 */
public interface RefundPaymentUseCase {

    /** SUCCEEDED → REFUNDED. @return {@code true} si quedó REFUNDED (ahora o antes); {@code false} si no existe o no estaba cobrado */
    boolean refund(UUID paymentId);

    /** Lo mismo para el pago cobrado de una reserva. @return {@code true} si había uno cobrado y lo reembolsó */
    boolean refundForBooking(UUID bookingId);
}
