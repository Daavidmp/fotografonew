package com.photographynow.bookings.domain;

/** No existe, o no debe revelarse que existe (404). */
public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(String message) {
        super(message);
    }
}
