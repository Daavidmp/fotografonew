package com.photographynow.challenges.domain;

/** El reto no existe o no está publicado (para quien lo pregunta es lo mismo). */
public class ChallengeNotFoundException extends RuntimeException {

    public ChallengeNotFoundException() {
        super("El reto no existe");
    }
}
