package com.photographynow.references.infrastructure.adapter.out.progress;

import com.photographynow.progress.application.port.in.AwardBadgeUseCase;
import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import com.photographynow.references.application.port.out.ReferenceRewardsPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Recompensas de referencias: toca el contexto de progreso solo a través de sus puertos públicos de entrada. */
@Component
class ReferenceProgressAdapter implements ReferenceRewardsPort {

    private final AwardXpUseCase xp;
    private final AwardBadgeUseCase badges;
    private final RecordActivityUseCase activity;

    ReferenceProgressAdapter(AwardXpUseCase xp, AwardBadgeUseCase badges, RecordActivityUseCase activity) {
        this.xp = xp;
        this.badges = badges;
        this.activity = activity;
    }

    @Override
    public int awardXp(UUID userId, UUID attemptId, int amount) {
        // idempotente en progreso: si ya estaba concedido, "awarded" es false y aquí se devuelve 0
        return xp.award(userId, AwardXpUseCase.Source.REFERENCE, attemptId, amount).awarded() ? amount : 0;
    }

    @Override
    public boolean awardBadge(UUID userId, String badgeCode) {
        return badges.award(userId, badgeCode);
    }

    @Override
    public void recordActivity(UUID userId) {
        activity.recordToday(userId);
    }
}
