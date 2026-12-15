package com.photographynow.plans.domain;

public class PaymentNotAvailableException extends RuntimeException {

    public PaymentNotAvailableException() {
        super("El pago aún no está disponible");
    }
}
