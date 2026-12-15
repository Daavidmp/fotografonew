package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.domain.Reference;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Referencia para quien la gestiona: incluye el estado. */
record AdminReferenceResponse(UUID id, String title, String kind, String description, String imageUrl, String difficulty,
                              String status, List<GuideResponse> guides, Instant createdAt) {

    static AdminReferenceResponse from(Reference r) {
        return new AdminReferenceResponse(r.id(), r.content().title(), r.content().kind().name(), r.content().description(),
                r.content().imageUrl(), r.content().difficulty().name(), r.status().name(),
                r.content().guides().stream().map(GuideResponse::from).toList(), r.createdAt());
    }
}
