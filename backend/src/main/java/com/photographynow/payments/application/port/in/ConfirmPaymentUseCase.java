package com.photographynow.payments.application.port.in;

import java.util.UUID;

/**
 * Contrato público para el futuro webhook del proveedor. <b>No hay ningún endpoint HTTP que lo llame</b>: sería un
 * agujero (cualquiera se daría por pagado). Cuando se integre el proveedor, el webhook verificará la firma del
 * mensaje antes de llamar aquí.
 */
public interface ConfirmPaymentUseCase {

    /**
     * Pasa el pago de PENDING a SUCCEEDED con un UPDATE condicional y avisa a reservas para que confirme la suya.
     * No lanza. Es idempotente.
     *
     * @return {@code true} si el pago quedó cobrado (ahora o antes); {@code false} si no existe, ya estaba
     * FAILED o REFUNDED, o el identificador del proveedor ya lo usa otro pago. Si la reserva ya no estaba pendiente
     * (cancelada por impago), el pago se da por cobrado y se reembolsa en el acto: devuelve {@code true} y el pago
     * queda REFUNDED.
     */
    boolean confirm(UUID paymentId, String providerPaymentId);
}
