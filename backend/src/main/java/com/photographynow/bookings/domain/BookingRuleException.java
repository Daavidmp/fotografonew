package com.photographynow.bookings.domain;

/** La petición es válida pero incumple una regla de negocio: sin precio, reservarse a uno mismo, cancelar tarde... (422). */
public class BookingRuleException extends RuntimeException {

    public BookingRuleException(String message) {
        super(message);
    }
}
