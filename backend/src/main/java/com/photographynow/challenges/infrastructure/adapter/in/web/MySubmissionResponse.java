package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.application.SubmissionView;
import java.time.Instant;
import java.util.UUID;

/** Un envío mío con el enlace temporal a la foto ({@code photoUrl} es null si la foto ya no existe). */
record MySubmissionResponse(UUID id, UUID challengeId, String challengeTitle, UUID photoId, String photoUrl,
                            Instant photoUrlExpiresAt, String status, int xpAwarded, Instant submittedAt) {

    static MySubmissionResponse from(SubmissionView v) {
        var s = v.submission();
        return new MySubmissionResponse(s.id(), s.challengeId(), v.challengeTitle(), s.photoId(),
                v.photo() == null ? null : v.photo().url(), v.photo() == null ? null : v.photo().expiresAt(),
                s.status().name(), s.xpAwarded(), s.submittedAt());
    }
}
