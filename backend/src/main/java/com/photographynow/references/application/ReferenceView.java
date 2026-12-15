package com.photographynow.references.application;

import com.photographynow.references.domain.Reference;

/** Una referencia tal y como la ve una persona concreta: si la tiene en favoritos. */
public record ReferenceView(Reference reference, boolean favorite) {
}
