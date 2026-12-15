package com.photographynow.corrections.infrastructure.adapter.out.progress;

import com.photographynow.corrections.application.port.out.CorrectionRewardsPort;
import com.photographynow.progress.application.port.in.AwardBadgeUseCase;
import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Puente hacia el contexto de progreso, solo por sus puertos públicos. Un fallo aquí se registra pero no deshace la corrección. */
@Component("correctionsProgressAdapter")
class CorrectionProgressAdapter implements CorrectionRewardsPort {

    static final int DELIVERED_XP = 30;
    private static final Logger log = LoggerFactory.getLogger(CorrectionProgressAdapter.class);

    private final AwardXpUseCase xp;
    private final AwardBadgeUseCase badges;
    private final RecordActivityUseCase activity;

    CorrectionProgressAdapter(AwardXpUseCase xp, AwardBadgeUseCase badges, RecordActivityUseCase activity) {
        this.xp = xp;
        this.badges = badges;
        this.activity = activity;
    }

    @Override
    public void photoRequested(UUID studentId) {
        try {
            badges.award(studentId, "FIRST_PHOTO");
            activity.recordToday(studentId);
        } catch (RuntimeException e) {
            log.warn("No se pudo registrar el progreso de la petición de {}", studentId, e);
        }
    }

    @Override
    public void correctionDelivered(UUID studentId, UUID correctionId) {
        try {
            xp.award(studentId, AwardXpUseCase.Source.CORRECTION, correctionId, DELIVERED_XP);
        } catch (RuntimeException e) {
            log.warn("No se pudo conceder el XP de la corrección {}", correctionId, e);
        }
    }
}
