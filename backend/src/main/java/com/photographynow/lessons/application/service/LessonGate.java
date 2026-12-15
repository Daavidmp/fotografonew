package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.port.out.LessonAccessPort;
import com.photographynow.lessons.application.port.out.LoadLessonPort;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonLockedException;
import com.photographynow.lessons.domain.LessonNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Reglas de acceso compartidas por los casos de uso de las alumnas: solo publicadas, y candado premium. */
@Component
class LessonGate {

    private final LoadLessonPort loadLesson;
    private final LessonAccessPort access;

    LessonGate(LoadLessonPort loadLesson, LessonAccessPort access) {
        this.loadLesson = loadLesson;
        this.access = access;
    }

    /** La clase si existe y está publicada; si no, 404 (un borrador no se revela). */
    Lesson published(UUID lessonId) {
        return loadLesson.findById(lessonId).filter(Lesson::isPublished).orElseThrow(LessonNotFoundException::new);
    }

    boolean isLocked(Lesson lesson, UUID userId) {
        return lesson.premiumOnly() && !access.hasPremium(userId);
    }

    /** La clase publicada, o 403 si es premium y la persona no tiene acceso. */
    Lesson unlocked(UUID lessonId, UUID userId) {
        Lesson lesson = published(lessonId);
        if (isLocked(lesson, userId)) {
            throw new LessonLockedException();
        }
        return lesson;
    }
}
