package com.photographynow.challenges.domain;

/** Ya hay un envío de esta persona para este reto: solo se puede resolver una vez. */
public class AlreadySubmittedException extends RuntimeException {

    public AlreadySubmittedException() {
        super("Ya has enviado una foto para este reto");
    }
}
