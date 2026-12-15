package com.photographynow.lessons.infrastructure.adapter.out.progress;

import com.photographynow.lessons.application.port.out.LessonRewardsPort;
import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Único punto donde las clases tocan el contexto de progreso (XP y rachas), solo con sus puertos públicos.
 * Es best-effort: ver una clase nunca falla porque la gamificación falle.
 */
@Component("lessonsProgressRewardsAdapter")   // nombre propio: evita choques con adaptadores de otros contextos
class ProgressRewardsAdapter implements LessonRewardsPort {

    private static final Logger log = LoggerFactory.getLogger(ProgressRewardsAdapter.class);

    private final AwardXpUseCase awardXp;
    private final RecordActivityUseCase recordActivity;

    ProgressRewardsAdapter(AwardXpUseCase awardXp, RecordActivityUseCase recordActivity) {
        this.awardXp = awardXp;
        this.recordActivity = recordActivity;
    }

    @Override
    public void lessonCompleted(UUID userId, UUID lessonId, int xp) {
        try {
            awardXp.award(userId, AwardXpUseCase.Source.LESSON, lessonId, xp);
        } catch (RuntimeException e) {
            log.warn("No se pudo conceder el XP de la clase {}", lessonId, e);
        }
    }

    @Override
    public void activityToday(UUID userId) {
        try {
            recordActivity.recordToday(userId);
        } catch (RuntimeException e) {
            log.warn("No se pudo registrar la actividad de {}", userId, e);
        }
    }
}
