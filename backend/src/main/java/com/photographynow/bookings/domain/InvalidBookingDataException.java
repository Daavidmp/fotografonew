package com.photographynow.bookings.domain;

/** Datos mal formados o fuera de rango (400). */
public class InvalidBookingDataException extends RuntimeException {

    public InvalidBookingDataException(String message) {
        super(message);
    }
}
