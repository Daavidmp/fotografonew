package com.photographynow.corrections.domain;

/** Los datos de la petición de corrección incumplen una regla (demasiadas marcas, nota muy larga...). */
public class InvalidCorrectionException extends RuntimeException {

    public InvalidCorrectionException(String message) {
        super(message);
    }
}
