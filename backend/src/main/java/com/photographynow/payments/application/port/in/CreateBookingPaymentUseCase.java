package com.photographynow.payments.application.port.in;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.domain.Provider;
import java.util.UUID;

/** Contrato público: registra el pago pendiente de una reserva. Lo llama el contexto de reservas en su misma transacción. */
public interface CreateBookingPaymentUseCase {

    PaymentView create(Command command);

    record Command(UUID userId, UUID bookingId, int amountCents, String currency, Provider provider) {
    }
}
