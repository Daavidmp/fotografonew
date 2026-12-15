package com.photographynow.references.application.port.out;

import com.photographynow.references.application.PhotoLink;
import java.util.Optional;
import java.util.UUID;

/** Lo que este contexto necesita saber de las fotos, que viven en otro contexto. */
public interface ReferencePhotosPort {

    /** {@code true} si la foto existe, no está borrada y es de {@code ownerId}. */
    boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId);

    /** Enlace temporal para ver la foto, o vacío si ya no existe. */
    Optional<PhotoLink> linkFor(UUID photoId);
}
