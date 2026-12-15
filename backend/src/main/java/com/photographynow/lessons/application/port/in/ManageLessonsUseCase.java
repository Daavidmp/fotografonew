package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.application.Actor;
import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonContent;
import java.util.List;
import java.util.UUID;

/**
 * Gestión de clases por instructoras y administradoras. Todo lanza
 * {@link com.photographynow.lessons.domain.NotAllowedToManageException} si no lo son, y
 * {@link com.photographynow.lessons.domain.LessonNotFoundException} si la clase es de otra persona (no se revela).
 */
public interface ManageLessonsUseCase {

    /** Crea un borrador. */
    Lesson create(Actor actor, LessonContent content);

    /** Reemplaza el contenido (capítulos y temas en bloque). Una archivada no se edita. */
    Lesson update(Actor actor, UUID lessonId, LessonContent content);

    Lesson get(Actor actor, UUID lessonId);

    /** Mis clases, en cualquier estado, las más recientes primero. */
    List<LessonItem> mine(Actor actor, Paging paging);
}
