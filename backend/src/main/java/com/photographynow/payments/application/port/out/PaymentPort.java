package com.photographynow.payments.application.port.out;

import com.photographynow.payments.application.Paging;
import com.photographynow.payments.domain.Payment;
import com.photographynow.payments.domain.PaymentStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentPort {

    void insert(Payment payment);

    Optional<Payment> find(UUID id);

    List<Payment> findByUser(UUID userId, Paging paging);

    /**
     * UPDATE condicional PENDING → SUCCEEDED que además anota el identificador del proveedor (si lo hay). No cambia nada
     * si el pago ya no está pendiente o si ese identificador ya lo usa otro pago del mismo proveedor.
     */
    boolean markSucceeded(UUID id, String providerPaymentId);

    /** UPDATE condicional de estado: solo cambia si el pago sigue en {@code from}. */
    boolean transition(UUID id, PaymentStatus from, PaymentStatus to);

    /** UPDATE condicional SUCCEEDED → REFUNDED de los pagos cobrados de la reserva. {@code true} si alguno cambió. */
    boolean refundSucceededOfBooking(UUID bookingId);
}
