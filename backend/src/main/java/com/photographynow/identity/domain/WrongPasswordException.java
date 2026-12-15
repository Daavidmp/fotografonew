package com.photographynow.identity.domain;

/**
 * La contraseña actual no coincide al confirmar una acción sensible de la propia cuenta (ver o cambiar sus datos).
 * Va aparte de {@link InvalidCredentialsException} porque quien la recibe ya tiene sesión: no es un 401.
 */
public class WrongPasswordException extends RuntimeException {

    public WrongPasswordException() {
        super("La contraseña no es correcta");
    }
}
