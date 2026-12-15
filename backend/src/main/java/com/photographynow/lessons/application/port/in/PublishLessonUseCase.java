package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.domain.Lesson;
import java.util.UUID;

/** Publicar y archivar (mismas reglas de acceso que {@link ManageLessonsUseCase}). */
public interface PublishLessonUseCase {

    /** Valida las reglas de publicación. Publicar una ya publicada no cambia nada. Una archivada no se publica. */
    Lesson publish(Actor actor, UUID lessonId);

    /** Desde cualquier estado distinto de archivada; repetirlo no cambia nada. */
    Lesson archive(Actor actor, UUID lessonId);
}
