package com.photographynow.references.infrastructure.adapter.in.web;

import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Guide;
import com.photographynow.references.domain.GuideAspect;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import java.util.List;

/** Cuerpo de crear/editar una referencia. Las reglas las valida el dominio ({@link Reference.Content}). */
record ReferenceRequest(String title, ReferenceKind kind, String description, String imageUrl, Difficulty difficulty,
                        List<GuideRequest> guides) {

    record GuideRequest(GuideAspect aspect, String body) {
    }

    Reference.Content toContent() {
        List<Guide> domainGuides = guides == null ? List.of() : guides.stream().map(g -> new Guide(g.aspect(), g.body())).toList();
        return new Reference.Content(title, kind, description, imageUrl, difficulty, domainGuides);
    }
}
