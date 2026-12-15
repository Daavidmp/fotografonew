package com.photographynow.lessons.application.port.out;

import com.photographynow.lessons.domain.Lesson;
import java.util.Optional;
import java.util.UUID;

public interface LoadLessonPort {

    /** La clase completa (temas y capítulos), en cualquier estado. */
    Optional<Lesson> findById(UUID lessonId);
}
