package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.domain.Challenge;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Reto para quien lo gestiona: incluye el estado y no depende del nivel de nadie. */
record AdminChallengeResponse(UUID id, String title, String description, String category, int minLevel, int xpReward,
                              Integer estimatedMinutes, String thumbnailUrl, UUID lessonId, String status,
                              List<TipResponse> tips, Instant createdAt, Instant updatedAt) {

    static AdminChallengeResponse from(Challenge c) {
        return new AdminChallengeResponse(c.id(), c.title(), c.content().description(), c.content().category().name(),
                c.minLevel(), c.xpReward(), c.content().estimatedMinutes(), c.content().thumbnailUrl(),
                c.content().lessonId(), c.status().name(), c.content().tips().stream().map(TipResponse::from).toList(),
                c.createdAt(), c.updatedAt());
    }
}
