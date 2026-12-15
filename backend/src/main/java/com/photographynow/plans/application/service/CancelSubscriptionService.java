package com.photographynow.plans.application.service;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.application.port.in.CancelSubscriptionUseCase;
import com.photographynow.plans.application.port.out.CancelSubscriptionPort;
import com.photographynow.plans.application.port.out.LoadPlanPort;
import com.photographynow.plans.application.port.out.LoadSubscriptionPort;
import com.photographynow.plans.domain.NoLiveSubscriptionException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CancelSubscriptionService implements CancelSubscriptionUseCase {

    private final CancelSubscriptionPort cancelSubscription;
    private final LoadSubscriptionPort loadSubscription;
    private final LoadPlanPort loadPlan;
    private final Clock clock;

    CancelSubscriptionService(CancelSubscriptionPort cancelSubscription, LoadSubscriptionPort loadSubscription,
                              LoadPlanPort loadPlan, Clock clock) {
        this.cancelSubscription = cancelSubscription;
        this.loadSubscription = loadSubscription;
        this.loadPlan = loadPlan;
        this.clock = clock;
    }

    @Override
    public SubscriptionView cancel(UUID userId) {
        Instant now = clock.instant();
        if (!cancelSubscription.cancelAtPeriodEnd(userId, now)) {
            throw new NoLiveSubscriptionException();
        }
        var subscription = loadSubscription.findLive(userId).orElseThrow(NoLiveSubscriptionException::new);
        var plan = loadPlan.findByCode(subscription.planCode()).orElseThrow(NoLiveSubscriptionException::new);
        return SubscriptionView.of(subscription, plan, now);
    }
}
