package com.photographynow.corrections.infrastructure.adapter.in.web;

import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Topic;
import java.time.Instant;
import java.util.List;

/** Versión corta para los listados. El detalle (con el enlace a la foto) se pide por separado. */
record CorrectionSummaryResponse(String id, String photoId, CorrectionStatus status, List<Topic> topics,
                                 int marks, int suggestions, Instant requestedAt, Instant acceptedAt, Instant completedAt) {

    static CorrectionSummaryResponse from(Correction c) {
        return new CorrectionSummaryResponse(c.id().toString(), c.photoId().toString(), c.status(),
                c.topics().stream().sorted().toList(), c.marks().size(), c.suggestions().size(),
                c.requestedAt(), c.acceptedAt(), c.completedAt());
    }
}
