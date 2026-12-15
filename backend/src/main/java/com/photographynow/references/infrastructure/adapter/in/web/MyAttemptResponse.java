package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.AttemptView;
import java.time.Instant;
import java.util.UUID;

/** Un intento mío con el enlace temporal a la foto ({@code photoUrl} es null si la foto ya no existe). */
record MyAttemptResponse(UUID id, UUID referenceId, String referenceTitle, UUID photoId, String photoUrl,
                         Instant photoUrlExpiresAt, Instant createdAt) {

    static MyAttemptResponse from(AttemptView v) {
        var a = v.attempt();
        return new MyAttemptResponse(a.id(), a.referenceId(), v.referenceTitle(), a.photoId(),
                v.photo() == null ? null : v.photo().url(), v.photo() == null ? null : v.photo().expiresAt(), a.createdAt());
    }
}
