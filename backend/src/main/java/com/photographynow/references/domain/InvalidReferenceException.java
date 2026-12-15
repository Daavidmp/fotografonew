package com.photographynow.references.domain;

/** Los datos de una referencia no cumplen las reglas. */
public class InvalidReferenceException extends RuntimeException {

    public InvalidReferenceException(String message) {
        super(message);
    }
}
