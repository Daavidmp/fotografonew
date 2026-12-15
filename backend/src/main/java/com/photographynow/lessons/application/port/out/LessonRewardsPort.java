package com.photographynow.lessons.application.port.out;

import java.util.UUID;

/** Efectos de ver clases en la gamificación. Best-effort: no lanza y un fallo nunca rompe la petición. */
public interface LessonRewardsPort {

    /** Pide XP por completar la clase (idempotente por persona y clase en el contexto de progreso). */
    void lessonCompleted(UUID userId, UUID lessonId, int xp);

    /** Marca el día de hoy como día con actividad. */
    void activityToday(UUID userId);
}
