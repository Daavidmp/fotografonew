package com.photographynow.plans.application.port.in;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.domain.BillingInterval;
import java.util.UUID;

/** Empezar una suscripción desde la app. Sin pasarela de pago, solo es posible con la prueba gratuita del plan. */
public interface StartSubscriptionUseCase {

    /**
     * @throws com.photographynow.plans.domain.PlanNotFoundException            si el plan no existe o no está activo
     * @throws com.photographynow.plans.domain.FreePlanNotPurchasableException si es el plan FREE
     * @throws com.photographynow.plans.domain.AlreadySubscribedException       si ya tiene una suscripción vigente
     * @throws com.photographynow.plans.domain.PaymentNotAvailableException     si no hay prueba gratuita que ofrecer
     */
    SubscriptionView start(UUID userId, String planCode, BillingInterval interval);
}
