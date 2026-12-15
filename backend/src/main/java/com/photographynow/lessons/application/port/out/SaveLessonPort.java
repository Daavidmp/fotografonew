package com.photographynow.lessons.application.port.out;

import com.photographynow.lessons.domain.Lesson;
import java.time.Instant;
import java.util.UUID;

public interface SaveLessonPort {

    void insert(Lesson lesson);

    /** Reemplaza contenido, temas y capítulos. Devuelve false si no existe o está archivada. */
    boolean update(Lesson lesson);

    /**
     * UPDATE condicional: solo pasa de DRAFT a PUBLISHED si tiene algún tema. Devuelve false si no cambió nada
     * (ya publicada, archivada, sin temas o inexistente).
     */
    boolean publish(UUID lessonId, Instant at);

    /** UPDATE condicional: archiva si no lo estaba. Devuelve false si no cambió nada. */
    boolean archive(UUID lessonId);
}
