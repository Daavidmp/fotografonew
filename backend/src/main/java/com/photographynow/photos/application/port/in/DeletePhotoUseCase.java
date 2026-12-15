package com.photographynow.photos.application.port.in;

import com.photographynow.photos.domain.PhotoId;
import java.util.UUID;

/** Borrar una foto propia. */
public interface DeletePhotoUseCase {

    /** @throws com.photographynow.photos.domain.PhotoNotFoundException si no existe, ya está borrada o no es del solicitante */
    void delete(UUID requesterId, PhotoId photoId);
}
