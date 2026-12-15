package com.photographynow.lessons.application.port.out;

import java.util.UUID;

/** Lo que las clases necesitan saber del plan de una persona. No lanza. */
public interface LessonAccessPort {

    boolean hasPremium(UUID userId);
}
