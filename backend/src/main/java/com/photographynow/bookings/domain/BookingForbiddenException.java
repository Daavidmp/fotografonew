package com.photographynow.bookings.domain;

/** La persona está identificada pero no tiene permiso para esta acción (403). */
public class BookingForbiddenException extends RuntimeException {

    public BookingForbiddenException(String message) {
        super(message);
    }
}
