package com.photographynow.bookings.domain;

import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Perfil público de quien enseña o corrige. {@code sessionPriceCents} nulo significa "precio aún sin definir":
 * mientras tanto nadie puede reservarle.
 */
public record StaffProfile(UUID userId, String headline, String bio, boolean acceptsCorrections,
                           boolean acceptsBookings, Integer sessionPriceCents, int sessionMinutes, Set<String> topics) {

    public static final int HEADLINE_MAX = 120;
    public static final int BIO_MAX = 2000;
    public static final int SESSION_MINUTES_MAX = 480;
    public static final int TOPICS_MAX = 20;

    public StaffProfile {
        Objects.requireNonNull(userId);
        headline = headline == null ? "" : headline.strip();
        if (headline.isEmpty() || headline.length() > HEADLINE_MAX) {
            throw new InvalidBookingDataException("El titular es obligatorio y admite hasta " + HEADLINE_MAX + " caracteres");
        }
        bio = bio == null || bio.isBlank() ? null : bio.strip();
        if (bio != null && bio.length() > BIO_MAX) {
            throw new InvalidBookingDataException("La biografía admite hasta " + BIO_MAX + " caracteres");
        }
        if (sessionPriceCents != null && sessionPriceCents < 0) {
            throw new InvalidBookingDataException("El precio no puede ser negativo");
        }
        if (sessionMinutes <= 0 || sessionMinutes > SESSION_MINUTES_MAX) {
            throw new InvalidBookingDataException("La duración de la sesión debe estar entre 1 y " + SESSION_MINUTES_MAX + " minutos");
        }
        Collection<String> given = topics == null ? Set.of() : topics;
        if (given.size() > TOPICS_MAX) {
            throw new InvalidBookingDataException("Hasta " + TOPICS_MAX + " temas");
        }
        topics = Collections.unmodifiableSortedSet(new TreeSet<>(given));
    }
}
