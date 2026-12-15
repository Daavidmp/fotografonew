package com.photographynow.plans.application.port.in;

/** Pasa a EXPIRED las suscripciones que terminaron y no se iban a renovar. */
public interface ExpireSubscriptionsUseCase {

    /** @return cuántas ha caducado */
    int expireDue();
}
