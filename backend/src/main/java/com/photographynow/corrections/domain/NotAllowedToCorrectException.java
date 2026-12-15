package com.photographynow.corrections.domain;

/** La persona no puede corregir: no es corrector, o es la autora de la foto. */
public class NotAllowedToCorrectException extends RuntimeException {

    public NotAllowedToCorrectException(String message) {
        super(message);
    }
}
