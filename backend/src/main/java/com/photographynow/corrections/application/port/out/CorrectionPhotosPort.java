package com.photographynow.corrections.application.port.out;

import com.photographynow.corrections.application.PhotoLink;
import java.util.Optional;
import java.util.UUID;

/** Lo que este contexto necesita saber de las fotos, que viven en otro contexto. */
public interface CorrectionPhotosPort {

    /** {@code true} si la foto existe, no está borrada y es de {@code ownerId}. */
    boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId);

    /**
     * Enlace temporal para ver la foto, o vacío si ya no existe (por ejemplo, la alumna la borró después de pedir
     * la corrección). No comprueba quién lo pide: eso lo decide el caso de uso.
     */
    Optional<PhotoLink> linkFor(UUID photoId);
}
