package com.photographynow.lessons.application.port.in;

import com.photographynow.lessons.application.LessonDetail;
import java.util.UUID;

public interface GetLessonUseCase {

    /**
     * Detalle de una clase PUBLISHED. Si es premium y la persona no lo es, se devuelve igual con {@code locked}
     * (sirve para enseñar el candado).
     *
     * @throws com.photographynow.lessons.domain.LessonNotFoundException si no existe o no está publicada
     */
    LessonDetail get(UUID userId, UUID lessonId);
}
