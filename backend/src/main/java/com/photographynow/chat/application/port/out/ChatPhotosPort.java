package com.photographynow.chat.application.port.out;

import com.photographynow.chat.application.PhotoLink;
import java.util.Optional;
import java.util.UUID;

/** Lo que el chat necesita saber de las fotos, que viven en otro contexto. */
public interface ChatPhotosPort {

    /** {@code true} si la foto existe, no está borrada y es de {@code ownerId}. */
    boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId);

    /** Enlace temporal para ver la foto, o vacío si ya no existe. No comprueba quién lo pide. */
    Optional<PhotoLink> linkFor(UUID photoId);
}
