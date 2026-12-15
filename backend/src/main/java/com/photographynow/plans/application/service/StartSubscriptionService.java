package com.photographynow.plans.application.service;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase;
import com.photographynow.plans.application.port.in.StartSubscriptionUseCase;
import com.photographynow.plans.domain.BillingInterval;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class StartSubscriptionService implements StartSubscriptionUseCase {

    private final SubscriptionCreator creator;

    StartSubscriptionService(SubscriptionCreator creator) {
        this.creator = creator;
    }

    @Override
    public SubscriptionView start(UUID userId, String planCode, BillingInterval interval) {
        // Sin pasarela de pago todavía: solo puede salir adelante con la prueba gratuita.
        return creator.create(new ActivateSubscriptionUseCase.Command(userId, planCode, interval, null, null), false);
    }
}
