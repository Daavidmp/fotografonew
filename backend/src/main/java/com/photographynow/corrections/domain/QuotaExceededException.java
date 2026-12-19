package com.photographynow.corrections.domain;

/** Se ha agotado el cupo diario de correcciones del plan. */
public class QuotaExceededException extends RuntimeException {

    private final int quota;

    public QuotaExceededException(int quota) {
        super("Has usado las " + quota + " corrección(es) de hoy. Vuelve mañana o pásate a Premium para pedir sin límite.");
        this.quota = quota;
    }

    public int quota() {
        return quota;
    }
}
