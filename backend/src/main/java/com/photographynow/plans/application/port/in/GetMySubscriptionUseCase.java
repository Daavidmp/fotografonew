package com.photographynow.plans.application.port.in;

import com.photographynow.plans.application.SubscriptionView;
import java.util.UUID;

/** Lo que tengo ahora: mi suscripción vigente o, si no tengo, el plan gratuito. Nunca falla por no tener suscripción. */
public interface GetMySubscriptionUseCase {

    SubscriptionView get(UUID userId);
}
