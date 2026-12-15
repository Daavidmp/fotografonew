package com.photographynow.photos.application.port.in;

import com.photographynow.photos.domain.Photo;
import java.util.UUID;

/** Subir una foto propia. */
public interface UploadPhotoUseCase {

    /**
     * @throws com.photographynow.photos.domain.PhotoTooLargeException     si supera los 25 MB
     * @throws com.photographynow.photos.domain.UnsupportedImageException  si no es un JPEG o PNG válido
     */
    Photo upload(Command command);

    record Command(UUID ownerId, byte[] content) {
    }
}
