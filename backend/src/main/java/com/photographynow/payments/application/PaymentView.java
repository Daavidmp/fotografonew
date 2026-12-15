package com.photographynow.payments.application;

import com.photographynow.payments.domain.Payment;
import com.photographynow.payments.domain.PaymentStatus;
import com.photographynow.payments.domain.Provider;
import java.time.Instant;
import java.util.UUID;

/** Lo que se enseña de un pago (no se expone el identificador interno del proveedor). */
public record PaymentView(UUID id, UUID userId, UUID bookingId, int amountCents, String currency, PaymentStatus status,
                          Provider provider, Instant createdAt) {

    public static PaymentView of(Payment p) {
        return new PaymentView(p.id(), p.userId(), p.bookingId(), p.amountCents(), p.currency(), p.status(),
                p.provider(), p.createdAt());
    }
}
