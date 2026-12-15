package com.photographynow.lessons.domain;

/** La persona no es instructora ni administradora. */
public class NotAllowedToManageException extends RuntimeException {

    public NotAllowedToManageException() {
        super("Solo las instructoras pueden gestionar clases");
    }
}
