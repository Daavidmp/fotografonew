package com.photographynow.plans.application.service;

import com.photographynow.plans.application.port.in.PremiumAccessUseCase;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.domain.Plan;
import com.photographynow.plans.domain.Subscription;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contrato público para los demás contextos: no lanza por casos normales, solo responde. */
@Service
@Transactional(readOnly = true)
class PremiumAccessService implements PremiumAccessUseCase {

    private final LoadSubscriptionPort loadSubscription;
    private final LoadPlanPort loadPlan;
    private final Clock clock;

    PremiumAccessService(LoadSubscriptionPort loadSubscription, LoadPlanPort loadPlan, Clock clock) {
        this.loadSubscription = loadSubscription;
        this.loadPlan = loadPlan;
        this.clock = clock;
    }

    @Override
    public boolean hasPremium(UUID userId) {
        Instant now = clock.instant();
        return liveSubscription(userId, now)
                .flatMap(s -> loadPlan.findByCode(s.planCode()).map(plan -> s.grantsPremium(plan, now)))
                .orElse(false);
    }

    @Override
    public Optional<Integer> monthlyCorrectionQuota(UUID userId) {
        Plan plan = liveSubscription(userId, clock.instant())
                .flatMap(s -> loadPlan.findByCode(s.planCode()))
                .or(() -> loadPlan.findByCode(Plan.FREE_CODE))
                .orElse(null);
        // Si faltase hasta el plan FREE (no debería), la opción segura es no conceder correcciones.
        return plan == null ? Optional.of(0) : Optional.ofNullable(plan.monthlyCorrectionQuota());
    }

    private Optional<Subscription> liveSubscription(UUID userId, Instant now) {
        return loadSubscription.findLive(userId).filter(s -> s.isLiveAt(now));
    }
}
