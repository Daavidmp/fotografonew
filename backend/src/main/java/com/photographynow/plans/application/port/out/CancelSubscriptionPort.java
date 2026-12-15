package com.photographynow.plans.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface CancelSubscriptionPort {

    /**
     * Marca que la suscripción vigente (con el periodo sin terminar a fecha {@code now}) no se renueve.
     * Idempotente: marcarla otra vez también devuelve true.
     *
     * @return false si no hay ninguna suscripción vigente
     */
    boolean cancelAtPeriodEnd(UUID userId, Instant now);
}
