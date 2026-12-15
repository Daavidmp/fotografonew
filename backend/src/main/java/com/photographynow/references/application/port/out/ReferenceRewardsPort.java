package com.photographynow.references.application.port.out;

import java.util.UUID;

/** Recompensas por recrear una referencia; las registra el contexto de progreso. */
public interface ReferenceRewardsPort {

    /** Pide el XP de un intento (idempotente por intento). Devuelve lo realmente concedido: 0 si ya estaba concedido. */
    int awardXp(UUID userId, UUID attemptId, int amount);

    /** Concede una insignia por su código; {@code true} si era nueva. */
    boolean awardBadge(UUID userId, String badgeCode);

    /** Anota actividad hoy (para la racha). */
    void recordActivity(UUID userId);
}
