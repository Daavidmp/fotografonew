package com.photographynow.payments.domain;

/** Quién cobra. Coincide con la restricción de la tabla {@code payments}. */
public enum Provider {
    STRIPE,
    APPLE,
    GOOGLE
}
