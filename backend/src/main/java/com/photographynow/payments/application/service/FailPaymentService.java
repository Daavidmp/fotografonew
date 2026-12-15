package com.photographynow.payments.application.service;

import com.photographynow.payments.application.port.in.FailPaymentUseCase;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.PaymentStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class FailPaymentService implements FailPaymentUseCase {

    private final PaymentPort payments;

    FailPaymentService(PaymentPort payments) {
        this.payments = payments;
    }

    @Override
    public boolean fail(UUID paymentId) {
        if (paymentId == null) {
            return false;
        }
        if (payments.transition(paymentId, PaymentStatus.PENDING, PaymentStatus.FAILED)) {
            return true;
        }
        return payments.find(paymentId).map(p -> p.status() == PaymentStatus.FAILED).orElse(false);   // idempotente
    }
}
