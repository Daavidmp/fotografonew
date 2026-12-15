package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.domain.Challenge;
import java.util.UUID;

/** Reto del catálogo, sin consejos, con lo que depende de quién mira. */
record ChallengeSummaryResponse(UUID id, String title, String description, String category, int minLevel, int xpReward,
                                Integer estimatedMinutes, String thumbnailUrl, UUID lessonId, boolean locked,
                                boolean submitted) {

    static ChallengeSummaryResponse from(ChallengeView view) {
        Challenge c = view.challenge();
        return new ChallengeSummaryResponse(c.id(), c.title(), c.content().description(), c.content().category().name(),
                c.minLevel(), c.xpReward(), c.content().estimatedMinutes(), c.content().thumbnailUrl(),
                c.content().lessonId(), view.locked(), view.submitted());
    }
}
