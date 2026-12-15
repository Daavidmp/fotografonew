package com.photographynow.corrections.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Cupo mensual de correcciones de una persona y cuántas lleva gastadas. */
public interface CorrectionQuotaPort {

    /** Correcciones al mes que permite su plan; vacío = sin límite. */
    Optional<Integer> monthlyQuota(UUID studentId);

    /**
     * Cuántas ha pedido desde {@code since} (las canceladas no cuentan). Además toma un cerrojo por persona hasta el
     * final de la transacción: dos peticiones simultáneas no pueden colarse las dos por el último hueco del cupo.
     */
    int usedSinceLocking(UUID studentId, Instant since);
}
