package com.photographynow.lessons.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface LessonFavoritesPort {

    /** Idempotente. */
    void add(UUID userId, UUID lessonId, Instant now);

    /** Idempotente. */
    void remove(UUID userId, UUID lessonId);

    boolean isFavorite(UUID userId, UUID lessonId);
}
