package com.photographynow.plans.application.port.out;

import java.time.Instant;

public interface ExpireSubscriptionsPort {

    /**
     * En un solo UPDATE, pasa a EXPIRED las vigentes cuyo periodo terminó a fecha {@code now} y que son pruebas
     * gratuitas o tienen marcada la cancelación al final del periodo.
     *
     * @return cuántas ha pasado
     */
    int expireDue(Instant now);
}
