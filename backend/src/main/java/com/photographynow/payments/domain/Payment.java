package com.photographynow.payments.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro de un pago. Ciclo de vida: PENDING → SUCCEEDED | FAILED, y SUCCEEDED → REFUNDED. Por ahora solo se crean
 * pagos de reservas ({@code bookingId}); los de suscripción llegarán con su propio contexto, y mientras tanto
 * se leen con {@code bookingId} nulo.
 */
public record Payment(UUID id, UUID userId, UUID bookingId, int amountCents, String currency, PaymentStatus status,
                      Provider provider, String providerPaymentId, Instant createdAt) {

    public Payment {
        Objects.requireNonNull(id);
        Objects.requireNonNull(userId);
        Objects.requireNonNull(status);
        Objects.requireNonNull(provider);
        Objects.requireNonNull(createdAt);
        if (amountCents < 0) {
            throw new InvalidPaymentException("El importe no puede ser negativo");
        }
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new InvalidPaymentException("La moneda debe ser un código ISO de tres letras mayúsculas");
        }
    }

    /** Pago de una reserva recién creado, a la espera de que el proveedor lo cobre. */
    public static Payment pendingForBooking(UUID userId, UUID bookingId, int amountCents, String currency,
                                            Provider provider, Instant now) {
        Objects.requireNonNull(bookingId);
        return new Payment(UUID.randomUUID(), userId, bookingId, amountCents, currency, PaymentStatus.PENDING,
                provider, null, now);
    }
}
