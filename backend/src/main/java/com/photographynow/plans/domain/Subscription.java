package com.photographynow.plans.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** La suscripción de una persona a un plan. Inmutable: los cambios de estado se hacen atómicamente en la base de datos. */
public record Subscription(UUID id, UUID userId, String planCode, SubscriptionStatus status, BillingInterval interval,
                           Instant trialEndsAt, Instant currentPeriodStart, Instant currentPeriodEnd,
                           boolean cancelAtPeriodEnd, Provider provider, String providerSubscriptionId) {

    public Subscription {
        Objects.requireNonNull(id);
        Objects.requireNonNull(userId);
        Objects.requireNonNull(planCode);
        Objects.requireNonNull(status);
        Objects.requireNonNull(interval);
        Objects.requireNonNull(currentPeriodStart);
        Objects.requireNonNull(currentPeriodEnd);
        if (!currentPeriodEnd.isAfter(currentPeriodStart)) {
            throw new IllegalArgumentException("El periodo debe terminar después de empezar");
        }
    }

    /** Prueba gratuita: vigente hasta {@code now + trialDays}. */
    public static Subscription startTrial(UUID userId, Plan plan, BillingInterval interval, Instant now,
                                          Provider provider, String providerSubscriptionId) {
        Instant end = now.plus(Duration.ofDays(plan.trialDays()));
        return new Subscription(UUID.randomUUID(), userId, plan.code(), SubscriptionStatus.TRIALING, interval,
                end, now, end, false, provider, providerSubscriptionId);
    }

    /** Suscripción de pago ya confirmada: un periodo completo desde ahora. */
    public static Subscription startPaid(UUID userId, Plan plan, BillingInterval interval, Instant now,
                                         Provider provider, String providerSubscriptionId) {
        return new Subscription(UUID.randomUUID(), userId, plan.code(), SubscriptionStatus.ACTIVE, interval,
                null, now, interval.endOfPeriodStartingAt(now), false, provider, providerSubscriptionId);
    }

    /** Vigente a fecha {@code now}: estado vivo y periodo sin terminar. */
    public boolean isLiveAt(Instant now) {
        return status.isLive() && currentPeriodEnd.isAfter(now);
    }

    public boolean grantsPremium(Plan plan, Instant now) {
        return plan.allLessons() && isLiveAt(now);
    }
}
