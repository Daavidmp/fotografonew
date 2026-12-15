package com.photographynow.photos.application.service;

import com.photographynow.photos.application.port.in.DeletePhotoUseCase;
import com.photographynow.photos.application.port.out.LoadPhotoPort;
import com.photographynow.photos.application.port.out.PhotoFileStore;
import com.photographynow.photos.application.port.out.SavePhotoPort;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import com.photographynow.photos.domain.PhotoNotFoundException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DeletePhotoService implements DeletePhotoUseCase {

    private final LoadPhotoPort loadPhoto;
    private final SavePhotoPort savePhoto;
    private final PhotoFileStore fileStore;
    private final Clock clock;

    DeletePhotoService(LoadPhotoPort loadPhoto, SavePhotoPort savePhoto, PhotoFileStore fileStore, Clock clock) {
        this.loadPhoto = loadPhoto;
        this.savePhoto = savePhoto;
        this.fileStore = fileStore;
        this.clock = clock;
    }

    @Override
    public void delete(UUID requesterId, PhotoId photoId) {
        Photo photo = loadPhoto.findById(photoId)
                .filter(p -> !p.isDeleted() && p.isOwnedBy(requesterId))
                .orElseThrow(() -> new PhotoNotFoundException(photoId));

        photo.delete(clock.instant());
        savePhoto.save(photo);

        try {
            fileStore.delete(photo.storageKey());
        } catch (RuntimeException storageDown) {
            // La foto ya está borrada para el usuario. Si el almacén falla, el archivo queda huérfano
            // y lo retirará una limpieza periódica; no se le devuelve un error por algo que ya no ve.
        }
    }
}
