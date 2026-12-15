package com.photographynow.identity.domain;

import java.nio.charset.StandardCharsets;

/**
 * Contraseña en claro, solo mientras se procesa una petición. Nunca se guarda ni se muestra.
 * El máximo de 72 bytes es el límite de BCrypt: más allá, el algoritmo ignoraría el resto en silencio.
 */
public record RawPassword(String value) {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    public RawPassword {
        if (value == null || value.length() < MIN_LENGTH) {
            throw new InvalidUserDataException("La contraseña debe tener al menos " + MIN_LENGTH + " caracteres");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new InvalidUserDataException("La contraseña es demasiado larga");
        }
    }

    @Override
    public String toString() {
        return "RawPassword[****]";
    }
}
