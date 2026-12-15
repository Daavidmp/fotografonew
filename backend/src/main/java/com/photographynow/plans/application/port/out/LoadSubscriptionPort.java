package com.photographynow.plans.application.port.out;

import com.photographynow.plans.domain.Subscription;
import java.util.Optional;
import java.util.UUID;

public interface LoadSubscriptionPort {

    /** La suscripción en estado vivo (TRIALING, ACTIVE, PAST_DUE) de la persona; aún no mira si su periodo ya pasó. */
    Optional<Subscription> findLive(UUID userId);

    /** Si alguna vez tuvo una prueba gratuita, aunque ya esté caducada. */
    boolean hadTrial(UUID userId);
}
