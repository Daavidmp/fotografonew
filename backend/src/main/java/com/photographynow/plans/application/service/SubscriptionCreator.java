package com.photographynow.plans.application.service;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase;
import com.photographynow.plans.application.port.out.ExpireSubscriptionsPort;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.application.port.out.SaveSubscriptionPort;
import com.photographynow.plans.domain.AlreadySubscribedException;
import com.photographynow.plans.domain.PaymentNotAvailableException;
import com.photographynow.plans.domain.Plan;
import com.photographynow.plans.domain.PlanNotFoundException;
import com.photographynow.plans.domain.Subscription;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Las reglas de alta de una suscripción, comunes al alta desde la app (solo prueba gratuita)
 * y al alta con pago confirmado. Se ejecuta dentro de la transacción del caso de uso que la llama.
 */
@Component
class SubscriptionCreator {

    private final LoadPlanPort loadPlan;
    private final LoadSubscriptionPort loadSubscription;
    private final SaveSubscriptionPort saveSubscription;
    private final ExpireSubscriptionsPort expireSubscriptions;
    private final Clock clock;

    SubscriptionCreator(LoadPlanPort loadPlan, LoadSubscriptionPort loadSubscription,
                        SaveSubscriptionPort saveSubscription, ExpireSubscriptionsPort expireSubscriptions, Clock clock) {
        this.loadPlan = loadPlan;
        this.loadSubscription = loadSubscription;
        this.saveSubscription = saveSubscription;
        this.expireSubscriptions = expireSubscriptions;
        this.clock = clock;
    }

    /** @param paymentConfirmed false cuando aún no hay pasarela: entonces solo cabe la prueba gratuita */
    SubscriptionView create(ActivateSubscriptionUseCase.Command c, boolean paymentConfirmed) {
        Plan plan = loadPlan.findByCode(c.planCode()).filter(Plan::active)
                .orElseThrow(() -> new PlanNotFoundException(c.planCode()));
        plan.requirePurchasable();

        Instant now = clock.instant();
        // Una prueba ya terminada seguiría ocupando el hueco de "una vigente" hasta la próxima limpieza horaria.
        expireSubscriptions.expireDue(now);
        if (loadSubscription.findLive(c.userId()).isPresent()) {
            throw new AlreadySubscribedException();
        }

        boolean trial = plan.offersTrialTo(loadSubscription.hadTrial(c.userId()));
        if (!trial && !paymentConfirmed) {
            throw new PaymentNotAvailableException();
        }
        Subscription subscription = trial
                ? Subscription.startTrial(c.userId(), plan, c.interval(), now, c.provider(), c.providerSubscriptionId())
                : Subscription.startPaid(c.userId(), plan, c.interval(), now, c.provider(), c.providerSubscriptionId());

        // Atómico: con peticiones simultáneas, el índice único parcial deja pasar a una sola.
        if (!saveSubscription.insertIfNoLiveOne(subscription)) {
            throw new AlreadySubscribedException();
        }
        return SubscriptionView.of(subscription, plan, now);
    }
}
