package com.photographynow.progress.application.port.in;

import java.util.UUID;

/**
 * Puerto público: otros contextos suman XP con él. Idempotente por (persona, origen, id de origen).
 * No lanza excepciones en los casos normales (cantidad no positiva, logro repetido): devuelve el resultado.
 */
public interface AwardXpUseCase {

    AwardResult award(UUID userId, Source source, UUID sourceId, int amount);

    enum Source { LESSON, CHALLENGE, CORRECTION, REFERENCE, STREAK }

    /** {@code awarded} es false si no se sumó nada (ya estaba concedido o la cantidad no era positiva). */
    record AwardResult(boolean awarded, int totalXp, int level) {
    }
}
