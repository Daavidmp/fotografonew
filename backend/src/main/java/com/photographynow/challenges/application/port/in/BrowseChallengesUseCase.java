package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.domain.ChallengeCategory;
import java.util.List;
import java.util.UUID;

/** Catálogo de retos para el alumnado: solo los publicados. */
public interface BrowseChallengesUseCase {

    /** Página del catálogo; {@code category} nulo = todas. Los retos vienen sin consejos. */
    List<ChallengeView> list(UUID userId, ChallengeCategory category, Paging paging);

    /** Detalle con consejos. @throws com.photographynow.challenges.domain.ChallengeNotFoundException si no está publicado */
    ChallengeView get(UUID userId, UUID challengeId);
}
