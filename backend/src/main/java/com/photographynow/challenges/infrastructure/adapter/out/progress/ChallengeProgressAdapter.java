package com.photographynow.challenges.infrastructure.adapter.out.progress;

import com.photographynow.challenges.application.port.out.ChallengeRewardsPort;
import com.photographynow.progress.application.port.in.AwardBadgeUseCase;
import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Recompensas de retos: toca el contexto de progreso solo a través de sus puertos públicos de entrada. */
@Component
class ChallengeProgressAdapter implements ChallengeRewardsPort {

    private final AwardXpUseCase xp;
    private final AwardBadgeUseCase badges;
    private final RecordActivityUseCase activity;

    ChallengeProgressAdapter(AwardXpUseCase xp, AwardBadgeUseCase badges, RecordActivityUseCase activity) {
        this.xp = xp;
        this.badges = badges;
        this.activity = activity;
    }

    @Override
    public int awardXp(UUID userId, UUID submissionId, int amount) {
        // idempotente en progreso: si ya estaba concedido, "awarded" es false y aquí se devuelve 0
        return xp.award(userId, AwardXpUseCase.Source.CHALLENGE, submissionId, amount).awarded() ? amount : 0;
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
