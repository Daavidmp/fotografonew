package com.photographynow.challenges.domain;

/** Los datos de un reto no cumplen las reglas (título vacío, nivel menor que 1...). */
public class InvalidChallengeException extends RuntimeException {

    public InvalidChallengeException(String message) {
        super(message);
    }
}
