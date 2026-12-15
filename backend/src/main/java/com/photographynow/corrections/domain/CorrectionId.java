package com.photographynow.corrections.domain;

import java.util.Objects;
import java.util.UUID;

public record CorrectionId(UUID value) {

    public CorrectionId {
        Objects.requireNonNull(value, "El identificador de la corrección es obligatorio");
    }

    public static CorrectionId generate() {
        return new CorrectionId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
