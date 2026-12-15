package com.photographynow.payments.application.service;

import com.photographynow.payments.application.port.in.ConfirmPaymentUseCase;
import com.photographynow.payments.application.port.out.BookingConfirmationPort;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.Payment;
import com.photographynow.payments.domain.PaymentStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cobrar y confirmar la reserva van en la misma transacción: o ocurren las dos cosas o ninguna. Si la reserva ya no
 * estaba pendiente (la canceló el programador por impago, o la alumna), el dinero recién cobrado se reembolsa.
 */
@Service
@Transactional
class ConfirmPaymentService implements ConfirmPaymentUseCase {

    private static final int PROVIDER_ID_MAX = 255;

    private final PaymentPort payments;
    private final BookingConfirmationPort bookings;

    ConfirmPaymentService(PaymentPort payments, BookingConfirmationPort bookings) {
        this.payments = payments;
        this.bookings = bookings;
    }

    @Override
    public boolean confirm(UUID paymentId, String providerPaymentId) {
        if (paymentId == null || (providerPaymentId != null && providerPaymentId.length() > PROVIDER_ID_MAX)) {
            return false;
        }
        Optional<Payment> found = payments.find(paymentId);
        if (found.isEmpty()) {
            return false;
        }
        Payment payment = found.get();
        switch (payment.status()) {
            case SUCCEEDED:
                return true;
            case FAILED, REFUNDED:
                return false;
            default:
                break;
        }

        if (!payments.markSucceeded(paymentId, providerPaymentId)) {
            // Otro hilo se adelantó, o el identificador del proveedor ya es de otro pago: se mira cómo quedó.
            return payments.find(paymentId).map(p -> p.status() == PaymentStatus.SUCCEEDED).orElse(false);
        }
        if (payment.bookingId() != null && !bookings.confirmPaid(payment.bookingId())) {
            payments.transition(paymentId, PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDED);
        }
        return true;
    }
}
