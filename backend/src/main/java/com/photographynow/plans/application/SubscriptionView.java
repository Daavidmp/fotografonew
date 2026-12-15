package com.photographynow.plans.application;

import com.photographynow.plans.domain.BillingInterval;
import com.photographynow.plans.domain.Plan;
import com.photographynow.plans.domain.Subscription;
import com.photographynow.plans.domain.SubscriptionStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Lo que una persona tiene hoy: su suscripción vigente junto con lo que le da su plan.
 * Quien no tiene ninguna ve el plan gratuito: {@code id}, {@code status}, {@code interval} y fechas son {@code null}.
 * Una cuota {@code null} es "sin límite".
 */
public record SubscriptionView(UUID id, String planCode, String planName, SubscriptionStatus status,
                               BillingInterval interval, Instant trialEndsAt, Instant currentPeriodStart,
                               Instant currentPeriodEnd, boolean cancelAtPeriodEnd, boolean premium,
                               Integer monthlyCorrectionQuota, boolean adFree) {

    public static SubscriptionView of(Subscription s, Plan plan, Instant now) {
        return new SubscriptionView(s.id(), plan.code(), plan.name(), s.status(), s.interval(), s.trialEndsAt(),
                s.currentPeriodStart(), s.currentPeriodEnd(), s.cancelAtPeriodEnd(), s.grantsPremium(plan, now),
                plan.monthlyCorrectionQuota(), plan.adFree());
    }

    /** El plan gratuito efectivo de quien no tiene suscripción vigente. */
    public static SubscriptionView free(Plan freePlan) {
        return new SubscriptionView(null, freePlan.code(), freePlan.name(), null, null, null, null, null, false,
                freePlan.allLessons(), freePlan.monthlyCorrectionQuota(), freePlan.adFree());
    }
}
