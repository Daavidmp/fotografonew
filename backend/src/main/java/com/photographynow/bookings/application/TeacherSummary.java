package com.photographynow.bookings.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Un profesor en el listado: nombre, titular, precio, duración, temas y su próximo hueco libre (nulo si no tiene). */
public record TeacherSummary(UUID userId, String displayName, String headline, Integer sessionPriceCents,
                             int sessionMinutes, List<String> topics, Instant nextSlotAt, String avatarUrl) {
    /** Sin foto de perfil. */
    public TeacherSummary(UUID userId, String displayName, String headline, Integer sessionPriceCents,
                          int sessionMinutes, List<String> topics, Instant nextSlotAt) {
        this(userId, displayName, headline, sessionPriceCents, sessionMinutes, topics, nextSlotAt, null);
    }
}
