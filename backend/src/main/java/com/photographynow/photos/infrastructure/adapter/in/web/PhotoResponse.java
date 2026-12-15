package com.photographynow.photos.infrastructure.adapter.in.web;

import com.photographynow.photos.domain.Photo;
import java.time.Instant;

/** Datos de una foto, sin enlace (lo que devuelve la subida: el cliente ya tiene el archivo). */
record PhotoResponse(String id, String contentType, long sizeBytes, int width, int height, Instant createdAt) {

    static PhotoResponse from(Photo photo) {
        return new PhotoResponse(photo.id().toString(), photo.format().contentType(), photo.sizeBytes(),
                photo.width(), photo.height(), photo.createdAt());
    }
}
