package com.photographynow.challenges.infrastructure.adapter.in.web;

import com.photographynow.challenges.domain.Submission;
import java.time.Instant;
import java.util.UUID;

record SubmissionResponse(UUID id, UUID challengeId, UUID photoId, String status, int xpAwarded, Instant submittedAt) {

    static SubmissionResponse from(Submission s) {
        return new SubmissionResponse(s.id(), s.challengeId(), s.photoId(), s.status().name(), s.xpAwarded(), s.submittedAt());
    }
}
