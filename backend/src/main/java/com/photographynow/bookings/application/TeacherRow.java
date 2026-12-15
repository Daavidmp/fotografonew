package com.photographynow.bookings.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Fila del listado de profesores tal como sale de la base de datos, sin el nombre (que viene del directorio). */
public record TeacherRow(UUID userId, String headline, Integer sessionPriceCents, int sessionMinutes,
                         List<String> topics, Instant nextSlotAt) {
}
