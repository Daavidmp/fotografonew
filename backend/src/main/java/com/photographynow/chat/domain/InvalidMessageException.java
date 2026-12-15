package com.photographynow.chat.domain;

/** El mensaje incumple una regla (vacío, demasiado largo...). */
public class InvalidMessageException extends RuntimeException {

    public InvalidMessageException(String message) {
        super(message);
    }
}
