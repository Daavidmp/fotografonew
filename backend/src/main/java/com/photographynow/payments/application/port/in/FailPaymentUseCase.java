package com.photographynow.payments.application.port.in;

import java.util.UUID;

/** Contrato público: el proveedor informa de que el cobro falló. No lanza. */
public interface FailPaymentUseCase {

    /** @return {@code true} si quedó FAILED (ahora o antes); {@code false} si no existe o ya estaba cobrado o reembolsado */
    boolean fail(UUID paymentId);
}
