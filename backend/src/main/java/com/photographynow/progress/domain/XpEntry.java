package com.photographynow.progress.domain;

import java.time.Instant;
import java.util.UUID;

/** Un movimiento del libro de XP. {@code sourceType} es el texto guardado (LESSON, CHALLENGE...). */
public record XpEntry(long id, int amount, String sourceType, UUID sourceId, Instant createdAt) {
}
