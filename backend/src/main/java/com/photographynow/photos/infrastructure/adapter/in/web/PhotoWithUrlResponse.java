package com.photographynow.photos.infrastructure.adapter.in.web;

import com.photographynow.photos.application.PhotoView;
import java.time.Instant;

/**
 * Datos de una foto más un enlace temporal para descargarla. El enlace caduca en {@code urlExpiresAt}:
 * si hace falta ver la foto más tarde, se vuelve a pedir esta misma consulta.
 */
record PhotoWithUrlResponse(String id, String contentType, long sizeBytes, int width, int height, Instant createdAt,
                            String url, Instant urlExpiresAt) {

    static PhotoWithUrlResponse from(PhotoView view) {
        var photo = view.photo();
        return new PhotoWithUrlResponse(photo.id().toString(), photo.format().contentType(), photo.sizeBytes(),
                photo.width(), photo.height(), photo.createdAt(), view.url().value(), view.url().expiresAt());
    }
}
