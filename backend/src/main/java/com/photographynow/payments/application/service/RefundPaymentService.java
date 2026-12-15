package com.photographynow.payments.application.service;

import com.photographynow.payments.application.port.in.RefundPaymentUseCase;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.PaymentStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RefundPaymentService implements RefundPaymentUseCase {

    private final PaymentPort payments;

    RefundPaymentService(PaymentPort payments) {
        this.payments = payments;
    }

    @Override
    public boolean refund(UUID paymentId) {
        if (paymentId == null) {
            return false;
        }
        if (payments.transition(paymentId, PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDED)) {
            return true;
        }
        return payments.find(paymentId).map(p -> p.status() == PaymentStatus.REFUNDED).orElse(false);   // idempotente
    }

    @Override
    public boolean refundForBooking(UUID bookingId) {
        return bookingId != null && payments.refundSucceededOfBooking(bookingId);
    }
}
