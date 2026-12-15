package com.photographynow.plans.application.service;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.GetMySubscriptionUseCase;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.domain.Plan;
import com.photographynow.plans.domain.Subscription;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetMySubscriptionService implements GetMySubscriptionUseCase {

    private final LoadSubscriptionPort loadSubscription;
    private final LoadPlanPort loadPlan;
    private final Clock clock;

    GetMySubscriptionService(LoadSubscriptionPort loadSubscription, LoadPlanPort loadPlan, Clock clock) {
        this.loadSubscription = loadSubscription;
        this.loadPlan = loadPlan;
        this.clock = clock;
    }

    @Override
    public SubscriptionView get(UUID userId) {
        Instant now = clock.instant();
        return loadSubscription.findLive(userId).filter(s -> s.isLiveAt(now))
                .flatMap(s -> loadPlan.findByCode(s.planCode()).map(plan -> SubscriptionView.of(s, plan, now)))
                .orElseGet(() -> SubscriptionView.free(
                        loadPlan.findByCode(Plan.FREE_CODE).orElseThrow(() -> new IllegalStateException("Falta el plan FREE"))));
    }
}
