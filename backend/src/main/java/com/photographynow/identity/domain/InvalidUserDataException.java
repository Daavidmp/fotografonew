package com.photographynow.identity.domain;

/** Un dato del usuario (correo, contraseña, nombre) incumple una regla de negocio. */
public class InvalidUserDataException extends RuntimeException {

    public InvalidUserDataException(String message) {
        super(message);
    }
}
