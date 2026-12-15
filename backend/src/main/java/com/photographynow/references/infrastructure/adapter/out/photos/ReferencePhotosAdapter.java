package com.photographynow.references.infrastructure.adapter.out.photos;

import com.photographynow.photos.application.port.in.PhotoLookupUseCase;
import com.photographynow.photos.domain.PhotoId;
import com.photographynow.references.application.PhotoLink;
import com.photographynow.references.application.port.out.ReferencePhotosPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Único punto donde referencias toca fotos, y solo a través de su puerto público de consulta. */
@Component
class ReferencePhotosAdapter implements ReferencePhotosPort {

    private final PhotoLookupUseCase photoLookup;

    ReferencePhotosAdapter(PhotoLookupUseCase photoLookup) {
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
