package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.AttemptResult;
import java.time.Instant;
import java.util.UUID;

record AttemptResponse(UUID id, UUID referenceId, UUID photoId, int xpAwarded, Instant createdAt) {

    static AttemptResponse from(AttemptResult result) {
        var a = result.attempt();
        return new AttemptResponse(a.id(), a.referenceId(), a.photoId(), result.xpAwarded(), a.createdAt());
    }
}
