package com.photographynow.identity.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Correo electrónico válido y normalizado (sin espacios y en minúsculas).
 * Normalizar aquí garantiza que "Ana@Mail.com" y "ana@mail.com" sean la misma cuenta.
 */
public record Email(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Email {
        if (value == null || value.isBlank()) {
            throw new InvalidUserDataException("El correo electrónico es obligatorio");
        }
        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new InvalidUserDataException("El correo electrónico no es válido");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
