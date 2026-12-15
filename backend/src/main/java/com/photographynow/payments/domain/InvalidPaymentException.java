package com.photographynow.payments.domain;

/** Un pago con datos imposibles (importe negativo, moneda mal escrita...). Es un error de programación, no de la persona. */
public class InvalidPaymentException extends IllegalArgumentException {

    public InvalidPaymentException(String message) {
        super(message);
    }
}
