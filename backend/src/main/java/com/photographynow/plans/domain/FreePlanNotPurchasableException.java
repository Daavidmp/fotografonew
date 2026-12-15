package com.photographynow.plans.domain;

public class FreePlanNotPurchasableException extends RuntimeException {

    public FreePlanNotPurchasableException() {
        super("El plan gratuito no se contrata: lo tienes por defecto");
    }
}
