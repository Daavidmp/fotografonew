package com.photographynow.identity.domain;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(UserId id) {
        super("No existe el usuario " + id);
    }

    public UserNotFoundException(Email email) {
        super("No existe el usuario " + email);
    }
}
