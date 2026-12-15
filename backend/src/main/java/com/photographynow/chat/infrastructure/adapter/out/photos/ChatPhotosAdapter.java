package com.photographynow.chat.infrastructure.adapter.out.photos;

import com.photographynow.chat.application.PhotoLink;
import com.photographynow.chat.application.port.out.ChatPhotosPort;
import com.photographynow.photos.application.port.in.PhotoLookupUseCase;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde el chat toca el contexto de fotos, y solo a través de su puerto de consulta público
 * ({@link PhotoLookupUseCase}). Si algún día las fotos pasan a ser un servicio aparte, solo cambia esta clase.
 */
@Component
class ChatPhotosAdapter implements ChatPhotosPort {

    private final PhotoLookupUseCase photoLookup;

    ChatPhotosAdapter(PhotoLookupUseCase photoLookup) {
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
