package com.photographynow.plans.domain;

public class AlreadySubscribedException extends RuntimeException {

    public AlreadySubscribedException() {
        super("Ya tienes una suscripción vigente");
    }
}
