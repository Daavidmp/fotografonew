package com.photographynow.references.domain;

/** La referencia no existe o no está publicada (para quien la pregunta es lo mismo). */
public class ReferenceNotFoundException extends RuntimeException {

    public ReferenceNotFoundException() {
        super("La referencia no existe");
    }
}
