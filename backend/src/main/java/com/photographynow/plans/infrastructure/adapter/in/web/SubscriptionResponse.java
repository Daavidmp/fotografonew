package com.photographynow.plans.infrastructure.adapter.in.web;

import com.photographynow.plans.application.SubscriptionView;
import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.UUID;

/** Mi plan. Sin suscripción vigente: el plan FREE, con {@code id}, {@code status}, {@code interval} y fechas a null. */
record SubscriptionResponse(UUID id, String planCode, String planName, SubscriptionStatus status,
                            BillingInterval interval, Instant trialEndsAt, Instant currentPeriodStart,
                            Instant currentPeriodEnd, boolean cancelAtPeriodEnd, boolean premium,
                            Integer monthlyCorrectionQuota, boolean adFree) {

    static SubscriptionResponse from(SubscriptionView v) {
        return new SubscriptionResponse(v.id(), v.planCode(), v.planName(), v.status(), v.interval(), v.trialEndsAt(),
                v.currentPeriodStart(), v.currentPeriodEnd(), v.cancelAtPeriodEnd(), v.premium(),
                v.monthlyCorrectionQuota(), v.adFree());
    }
}
