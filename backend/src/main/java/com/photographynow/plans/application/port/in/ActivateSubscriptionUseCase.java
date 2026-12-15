package com.photographynow.plans.application.port.in;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.Provider;
import java.util.UUID;

/**
 * Da de alta una suscripción con el pago ya resuelto por la pasarela (lo llamará el webhook de pagos).
 * Respeta "como máximo una vigente por usuario" y la prueba gratuita, que es de una sola vez: si el plan la tiene
 * y la persona nunca la usó, empieza en TRIALING; si no, en ACTIVE con un periodo completo.
 */
public interface ActivateSubscriptionUseCase {

    /**
     * @param provider               quién cobra; puede ser {@code null}
     * @param providerSubscriptionId identificador en la pasarela; puede ser {@code null}
     */
    record Command(UUID userId, String planCode, BillingInterval interval, Provider provider,
                   String providerSubscriptionId) {
    }

    /**
     * @throws com.photographynow.plans.domain.PlanNotFoundException            si el plan no existe o no está activo
     * @throws com.photographynow.plans.domain.FreePlanNotPurchasableException si es el plan FREE
     * @throws com.photographynow.plans.domain.AlreadySubscribedException       si ya tiene una suscripción vigente
     */
    SubscriptionView activate(Command command);
}
