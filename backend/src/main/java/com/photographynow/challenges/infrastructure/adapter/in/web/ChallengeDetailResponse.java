package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.domain.Challenge;
import java.util.List;
import java.util.UUID;

/** Detalle de un reto: lo del catálogo más los consejos ordenados. */
record ChallengeDetailResponse(UUID id, String title, String description, String category, int minLevel, int xpReward,
                               Integer estimatedMinutes, String thumbnailUrl, UUID lessonId, boolean locked,
                               boolean submitted, List<TipResponse> tips) {

    static ChallengeDetailResponse from(ChallengeView view) {
        Challenge c = view.challenge();
        return new ChallengeDetailResponse(c.id(), c.title(), c.content().description(), c.content().category().name(),
                c.minLevel(), c.xpReward(), c.content().estimatedMinutes(), c.content().thumbnailUrl(),
                c.content().lessonId(), view.locked(), view.submitted(),
                c.content().tips().stream().map(TipResponse::from).toList());
    }
}
