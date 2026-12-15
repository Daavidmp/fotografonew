package com.photographynow.challenges.domain;

/** La operación no es posible en el estado actual del reto (por ejemplo, publicar uno archivado). */
public class ChallengeStateException extends RuntimeException {

    public ChallengeStateException(String message) {
        super(message);
    }
}
