package com.photographynow.plans.domain;

public enum SubscriptionStatus {
    TRIALING, ACTIVE, PAST_DUE, CANCELLED, EXPIRED;

    /** Vigente: la única clase de estado de la que puede haber una por usuario. */
    public boolean isLive() {
        return this == TRIALING || this == ACTIVE || this == PAST_DUE;
    }
}
