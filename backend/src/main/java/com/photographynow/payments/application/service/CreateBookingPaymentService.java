package com.photographynow.payments.application.service;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.application.port.in.CreateBookingPaymentUseCase;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.Payment;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CreateBookingPaymentService implements CreateBookingPaymentUseCase {

    private final PaymentPort payments;
    private final Clock clock;

    CreateBookingPaymentService(PaymentPort payments, Clock clock) {
        this.payments = payments;
        this.clock = clock;
    }

    @Override
    public PaymentView create(Command command) {
        Payment payment = Payment.pendingForBooking(command.userId(), command.bookingId(), command.amountCents(),
                command.currency(), command.provider(), clock.instant());
        payments.insert(payment);
        return PaymentView.of(payment);
    }
}
