package com.photographynow.corrections.domain;

/** La corrección no está en el estado que esa acción necesita: otro corrector la cogió, la alumna la canceló, ya se completó... */
public class CorrectionNotOpenException extends RuntimeException {

    public CorrectionNotOpenException() {
        super("Esta corrección ya no está disponible");
    }

    public CorrectionNotOpenException(String message) {
        super(message);
    }
}
