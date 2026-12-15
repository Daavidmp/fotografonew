package com.photographynow.lessons.application.port.in;

import java.util.UUID;

/** Marcar y desmarcar favoritas. Ambas operaciones son idempotentes. */
public interface FavoriteLessonUseCase {

    /** @throws com.photographynow.lessons.domain.LessonNotFoundException si no está publicada */
    void add(UUID userId, UUID lessonId);

    void remove(UUID userId, UUID lessonId);
}
