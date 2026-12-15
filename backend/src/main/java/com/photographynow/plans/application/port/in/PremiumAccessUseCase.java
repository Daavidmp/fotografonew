package com.photographynow.plans.application.port.in;

import java.util.Optional;
import java.util.UUID;

/**
 * Lo que los demás contextos necesitan saber del plan de una persona. Contrato público: no lanza excepciones.
 */
public interface PremiumAccessUseCase {

    /** Verdadero si tiene una suscripción vigente (TRIALING, ACTIVE o PAST_DUE) sin caducar cuyo plan da todas las lecciones. */
    boolean hasPremium(UUID userId);

    /**
     * Correcciones al mes que le tocan; vacío significa sin límite. Sin suscripción vigente se aplica el plan FREE.
     */
    Optional<Integer> monthlyCorrectionQuota(UUID userId);
}
