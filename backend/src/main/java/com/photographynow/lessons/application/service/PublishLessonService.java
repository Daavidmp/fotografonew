package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.application.port.in.PublishLessonUseCase;
import com.photographynow.lessons.application.port.out.LoadLessonPort;
import com.photographynow.lessons.application.port.out.SaveLessonPort;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonNotEditableException;
import com.photographynow.lessons.domain.LessonNotFoundException;
import com.photographynow.lessons.domain.NotAllowedToManageException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class PublishLessonService implements PublishLessonUseCase {

    private final LoadLessonPort load;
    private final SaveLessonPort save;
    private final Clock clock;

    PublishLessonService(LoadLessonPort load, SaveLessonPort save, Clock clock) {
        this.load = load;
        this.save = save;
        this.clock = clock;
    }

    @Override
    public Lesson publish(Actor actor, UUID lessonId) {
        Lesson lesson = manageable(actor, lessonId);
        if (lesson.isPublished()) {
            return lesson;   // idempotente: no se toca published_at
        }
        lesson.ensurePublishable();
        if (!save.publish(lessonId, clock.instant())) {
            // Alguien cambió la clase entre la lectura y el UPDATE: se vuelve a mirar cómo quedó.
            Lesson now = load.findById(lessonId).orElseThrow(LessonNotFoundException::new);
            if (!now.isPublished()) {
                throw new LessonNotEditableException("La clase ha cambiado mientras se publicaba; revísala e inténtalo de nuevo");
            }
            return now;
        }
        return load.findById(lessonId).orElseThrow(LessonNotFoundException::new);
    }

    @Override
    public Lesson archive(Actor actor, UUID lessonId) {
        manageable(actor, lessonId);
        save.archive(lessonId);   // false = ya estaba archivada: nada que hacer
        return load.findById(lessonId).orElseThrow(LessonNotFoundException::new);
    }

    private Lesson manageable(Actor actor, UUID lessonId) {
        if (!actor.canManage()) {
            throw new NotAllowedToManageException();
        }
        return load.findById(lessonId)
                .filter(l -> l.isManageableBy(actor.userId(), actor.admin()))
                .orElseThrow(LessonNotFoundException::new);
    }
}
