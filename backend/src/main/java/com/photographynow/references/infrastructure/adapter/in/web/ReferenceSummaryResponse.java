package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.application.ReferenceView;
import com.photographynow.references.domain.Reference;
import java.util.UUID;

/** Referencia del catálogo, sin guías, con si es favorita de quien mira. */
record ReferenceSummaryResponse(UUID id, String title, String kind, String description, String imageUrl, String difficulty,
                                boolean favorite) {

    static ReferenceSummaryResponse from(ReferenceView view) {
        Reference r = view.reference();
        return new ReferenceSummaryResponse(r.id(), r.content().title(), r.content().kind().name(), r.content().description(),
                r.content().imageUrl(), r.content().difficulty().name(), view.favorite());
    }
}
