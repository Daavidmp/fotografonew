package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.domain.Reference;
import java.util.List;
import java.util.UUID;

/** Detalle: lo del catálogo más las guías "cómo recrearlo", ordenadas. */
record ReferenceDetailResponse(UUID id, String title, String kind, String description, String imageUrl, String difficulty,
                               boolean favorite, List<GuideResponse> guides) {

    static ReferenceDetailResponse from(ReferenceView view) {
        Reference r = view.reference();
        return new ReferenceDetailResponse(r.id(), r.content().title(), r.content().kind().name(), r.content().description(),
                r.content().imageUrl(), r.content().difficulty().name(), view.favorite(),
                r.content().guides().stream().map(GuideResponse::from).toList());
    }
}
