package com.photographynow.photos.application;

import com.photographynow.photos.domain.PhotoId;
import java.util.UUID;

/** Lo mínimo que otros contextos necesitan saber de una foto. */
public record PhotoSummary(PhotoId id, UUID ownerId, int width, int height) {
}
