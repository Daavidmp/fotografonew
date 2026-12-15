package com.photographynow.lessons.application.port.out;

import com.photographynow.lessons.application.LessonProgress;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface LessonProgressPort {

    /** Upsert atómico de la posición; no toca la fecha de completada. Devuelve el progreso resultante. */
    LessonProgress savePosition(UUID userId, UUID lessonId, int positionSeconds, Instant now);

    /**
     * Marca completada. Devuelve true solo la primera vez (la que fija la fecha); las demás, false.
     * Si no había progreso, la posición inicial es {@code positionIfNew}.
     */
    boolean markCompleted(UUID userId, UUID lessonId, int positionIfNew, Instant now);

    Optional<LessonProgress> find(UUID userId, UUID lessonId);
}
