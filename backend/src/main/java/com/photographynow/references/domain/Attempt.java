package com.photographynow.references.domain;

import java.time.Instant;
import java.util.UUID;

/** La foto con la que una persona intenta recrear una referencia. Puede intentarlo tantas veces como quiera. */
public record Attempt(UUID id, UUID referenceId, UUID userId, UUID photoId, Instant createdAt) {

    public Attempt {
        if (id == null || referenceId == null || userId == null || photoId == null || createdAt == null) {
            throw new IllegalArgumentException("Datos de intento no válidos");
        }
    }

    public static Attempt of(UUID referenceId, UUID userId, UUID photoId, Instant now) {
        return new Attempt(UUID.randomUUID(), referenceId, userId, photoId, now);
    }
}
