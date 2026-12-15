package com.photographynow.bookings.domain;

/** El estado actual no permite la operación: hueco ya cogido, solape, reserva que cambió de estado... (409). */
public class BookingConflictException extends RuntimeException {

    public BookingConflictException(String message) {
        super(message);
    }
}
