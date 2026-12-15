package com.photographynow.plans.domain;

public class PlanNotFoundException extends RuntimeException {

    public PlanNotFoundException(String code) {
        super("No existe el plan " + code);
    }
}
