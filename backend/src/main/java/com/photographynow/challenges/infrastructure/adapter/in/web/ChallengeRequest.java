package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import com.photographynow.challenges.domain.Tip;
import java.util.List;
import java.util.UUID;

/**
 * Cuerpo de crear/editar un reto. Las reglas las valida el dominio ({@link Challenge.Content}); aquí solo se
 * rellenan los valores por omisión: nivel mínimo 1 y recompensa 0.
 */
record ChallengeRequest(String title, String description, ChallengeCategory category, Integer minLevel, Integer xpReward,
                        Integer estimatedMinutes, String thumbnailUrl, UUID lessonId, List<TipRequest> tips) {

    record TipRequest(String topicCode, String title, String body) {
    }

    Challenge.Content toContent() {
        List<Tip> domainTips = tips == null ? List.of()
                : tips.stream().map(t -> new Tip(t.topicCode(), t.title(), t.body())).toList();
        return new Challenge.Content(title, description, category, minLevel == null ? 1 : minLevel,
                xpReward == null ? 0 : xpReward, estimatedMinutes, thumbnailUrl, lessonId, domainTips);
    }
}
