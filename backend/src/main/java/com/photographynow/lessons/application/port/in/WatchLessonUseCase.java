package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.application.LessonProgress;
import java.util.UUID;

/** Ver una clase: guardar por dónde va y completarla. */
public interface WatchLessonUseCase {

    /**
     * Guarda la posición (como máximo la duración; no desmarca una completada).
     *
     * @throws com.photographynow.lessons.domain.LessonNotFoundException si no está publicada
     * @throws com.photographynow.lessons.domain.LessonLockedException   si es premium y no tiene acceso
     */
    LessonProgress saveProgress(UUID userId, UUID lessonId, int positionSeconds);

    /** Idempotente: la fecha se fija la primera vez y el XP se pide solo entonces. */
    LessonProgress complete(UUID userId, UUID lessonId);
}
