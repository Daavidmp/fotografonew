package com.photographynow.corrections.domain;

/**
 * No existe, o existe pero quien pregunta no tiene por qué verla. Se responde igual en ambos casos
 * para no revelar qué correcciones hay.
 */
public class CorrectionNotFoundException extends RuntimeException {

    public CorrectionNotFoundException(CorrectionId id) {
        super("No existe la corrección " + id);
    }
}
