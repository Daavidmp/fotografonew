package com.photographynow.identity.domain;

/**
 * Correo o contraseña incorrectos. El mensaje es siempre el mismo, exista o no la cuenta
 * y esté o no suspendida, para no revelar qué correos están registrados.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Correo o contraseña incorrectos");
    }
}
