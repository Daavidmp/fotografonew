package com.photographynow.challenges.domain;

import java.time.Instant;
import java.util.UUID;

/** La foto con la que una persona resuelve un reto. Solo puede haber una por persona y reto. */
public record Submission(UUID id, UUID challengeId, UUID userId, UUID photoId, SubmissionStatus status,
                         int xpAwarded, Instant submittedAt) {

    public Submission {
        if (id == null || challengeId == null || userId == null || photoId == null || status == null
                || submittedAt == null || xpAwarded < 0) {
            throw new IllegalArgumentException("Datos de envío no válidos");
        }
    }

    public static Submission submit(UUID challengeId, UUID userId, UUID photoId, Instant now) {
        return new Submission(UUID.randomUUID(), challengeId, userId, photoId, SubmissionStatus.SUBMITTED, 0, now);
    }

    public Submission withXpAwarded(int xp) {
        return new Submission(id, challengeId, userId, photoId, status, xp, submittedAt);
    }
}
