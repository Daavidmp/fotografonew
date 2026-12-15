package com.photographynow.plans.domain;

import java.time.Instant;
import java.time.ZoneOffset;

/** Cada cuánto se cobra una suscripción. */
public enum BillingInterval {
    MONTH, YEAR;

    /** Cuándo termina un periodo que empieza en {@code start} (meses y años de calendario, en UTC). */
    public Instant endOfPeriodStartingAt(Instant start) {
        var from = start.atZone(ZoneOffset.UTC);
        return (this == MONTH ? from.plusMonths(1) : from.plusYears(1)).toInstant();
    }
}
