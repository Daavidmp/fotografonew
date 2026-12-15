package com.photographynow.photos.application.port.in;

import com.photographynow.photos.application.PhotoView;
import com.photographynow.photos.domain.PhotoId;
import java.util.UUID;

/** Ver una foto propia: datos y enlace temporal al archivo. */
public interface GetPhotoUseCase {

    /** @throws com.photographynow.photos.domain.PhotoNotFoundException si no existe, está borrada o no es del solicitante */
    PhotoView get(UUID requesterId, PhotoId photoId);
}
