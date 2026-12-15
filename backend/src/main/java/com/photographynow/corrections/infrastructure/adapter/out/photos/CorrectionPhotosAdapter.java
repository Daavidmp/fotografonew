package com.photographynow.corrections.infrastructure.adapter.out.photos;

import com.photographynow.corrections.application.PhotoLink;
import com.photographynow.corrections.application.port.out.CorrectionPhotosPort;
import com.photographynow.photos.application.port.in.PhotoLookupUseCase;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde el contexto de correcciones toca el de fotos, y solo a través de su puerto de consulta
 * ({@link PhotoLookupUseCase}). Si algún día las fotos pasan a ser un servicio aparte, solo cambia esta clase.
 */
@Component
class CorrectionPhotosAdapter implements CorrectionPhotosPort {

    private final PhotoLookupUseCase photoLookup;

    CorrectionPhotosAdapter(PhotoLookupUseCase photoLookup) {
        this.photoLookup = photoLookup;
    }

    @Override
    public boolean isActivePhotoOwnedBy(UUID photoId, UUID ownerId) {
        return photoLookup.findActive(new PhotoId(photoId)).map(photo -> photo.ownerId().equals(ownerId)).orElse(false);
    }

    @Override
    public Optional<PhotoLink> linkFor(UUID photoId) {
        return photoLookup.findSignedUrl(new PhotoId(photoId)).map(url -> new PhotoLink(url.value(), url.expiresAt()));
    }
}
