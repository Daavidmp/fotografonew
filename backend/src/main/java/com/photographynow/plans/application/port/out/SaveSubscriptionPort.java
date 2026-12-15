package com.photographynow.plans.application.port.out;

import com.photographynow.plans.domain.Subscription;

public interface SaveSubscriptionPort {

    /**
     * Guarda la suscripción solo si su dueña no tiene otra vigente. Atómico: con peticiones simultáneas gana una sola.
     *
     * @return false si ya había una vigente y no se ha guardado nada
     */
    boolean insertIfNoLiveOne(Subscription subscription);
}
