package com.photographynow.identity.domain;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(Email email) {
        super("Ya existe una cuenta con el correo " + email);
    }
}
