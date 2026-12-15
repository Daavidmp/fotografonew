package com.photographynow.plans.domain;

public class NoLiveSubscriptionException extends RuntimeException {

    public NoLiveSubscriptionException() {
        super("No tienes ninguna suscripción vigente");
    }
}
