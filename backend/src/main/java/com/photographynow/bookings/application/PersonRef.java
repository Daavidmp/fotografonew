package com.photographynow.bookings.application;

import java.util.UUID;

/** Lo mínimo que se enseña de la otra persona de una reserva. */
public record PersonRef(UUID id, String displayName, boolean active) {
}
