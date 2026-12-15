package com.photographynow.identity.domain;

import java.util.Objects;
import java.util.UUID;

/** Identificador de usuario. Se genera en el dominio, sin esperar a la base de datos. */
public record UserId(UUID value) {

    public UserId {
        Objects.requireNonNull(value, "El identificador de usuario es obligatorio");
    }

    public static UserId generate() {
        return new UserId(UUID.randomUUID());
    }

    public static UserId of(String value) {
        return new UserId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
