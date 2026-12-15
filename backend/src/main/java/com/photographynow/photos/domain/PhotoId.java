package com.photographynow.photos.domain;

import java.util.Objects;
import java.util.UUID;

public record PhotoId(UUID value) {

    public PhotoId {
        Objects.requireNonNull(value, "El identificador de la foto es obligatorio");
    }

    public static PhotoId generate() {
        return new PhotoId(UUID.randomUUID());
    }

    public static PhotoId of(String value) {
        return new PhotoId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
