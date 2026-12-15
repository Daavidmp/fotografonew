package com.photographynow.references.domain;

/** La operación no es posible en el estado actual de la referencia (por ejemplo, publicar una archivada). */
public class ReferenceStateException extends RuntimeException {

    public ReferenceStateException(String message) {
        super(message);
    }
}
