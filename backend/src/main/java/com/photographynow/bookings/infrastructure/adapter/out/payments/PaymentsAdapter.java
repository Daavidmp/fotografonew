package com.photographynow.bookings.infrastructure.adapter.out.payments;

import com.photographynow.bookings.application.port.out.BookingPaymentsPort;
import com.photographynow.payments.application.port.in.CreateBookingPaymentUseCase;
import com.photographynow.payments.application.port.in.RefundPaymentUseCase;
import com.photographynow.payments.domain.Provider;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde las reservas tocan el contexto de pagos, y solo a través de sus puertos públicos de entrada.
 * Aún no hay pasarela real: los pagos de reserva se registran con {@link Provider#STRIPE}, que es el que se
 * integrará primero; cuando el proveedor se elija por país o plataforma, solo cambia esta clase.
 */
@Component("bookingsPaymentsAdapter")
class PaymentsAdapter implements BookingPaymentsPort {

    private final CreateBookingPaymentUseCase createPayment;
    private final RefundPaymentUseCase refundPayment;

    PaymentsAdapter(CreateBookingPaymentUseCase createPayment, RefundPaymentUseCase refundPayment) {
        this.createPayment = createPayment;
        this.refundPayment = refundPayment;
    }

    @Override
    public UUID createPending(UUID studentId, UUID bookingId, int amountCents, String currency) {
        return createPayment.create(new CreateBookingPaymentUseCase.Command(studentId, bookingId, amountCents,
                currency, Provider.STRIPE)).id();
    }

    @Override
    public boolean refund(UUID bookingId) {
        return refundPayment.refundForBooking(bookingId);
    }
}
