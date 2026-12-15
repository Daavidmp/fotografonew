package com.photographynow.challenges.application.port.out;

import java.util.UUID;

/** Recompensas por resolver un reto; las registra el contexto de progreso. */
public interface ChallengeRewardsPort {

    /** Pide el XP de un envío (idempotente por envío). Devuelve lo realmente concedido: 0 si ya estaba concedido. */
    int awardXp(UUID userId, UUID submissionId, int amount);

    /** Concede una insignia por su código; {@code true} si era nueva. */
    boolean awardBadge(UUID userId, String badgeCode);

    /** Anota actividad hoy (para la racha). */
    void recordActivity(UUID userId);
}
