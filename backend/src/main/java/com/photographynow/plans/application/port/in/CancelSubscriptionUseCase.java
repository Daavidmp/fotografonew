package com.photographynow.plans.application.port.in;

import com.photographynow.plans.application.SubscriptionView;
import java.util.UUID;

/** Que la suscripción no se renueve: sigue vigente hasta el final del periodo. Repetirlo no cambia nada. */
public interface CancelSubscriptionUseCase {

    /** @throws com.photographynow.plans.domain.NoLiveSubscriptionException si no tiene ninguna vigente */
    SubscriptionView cancel(UUID userId);
}
