package com.photographynow.photos.infrastructure.adapter.out.persistence;

import com.photographynow.photos.application.port.out.LoadPhotoPort;
import com.photographynow.photos.application.port.out.SavePhotoPort;
import com.photographynow.photos.domain.ImageFormat;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implementa los puertos de fotos con JPA sobre PostgreSQL. */
@Component
class PhotoPersistenceAdapter implements LoadPhotoPort, SavePhotoPort {

    private final PhotoJpaRepository repository;

    PhotoPersistenceAdapter(PhotoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Photo> findById(PhotoId id) {
        return repository.findById(id.value()).map(PhotoPersistenceAdapter::toDomain);
    }

    @Override
    public Photo save(Photo photo) {
        return toDomain(repository.saveAndFlush(toEntity(photo)));
    }

    private static Photo toDomain(PhotoJpaEntity e) {
        ImageFormat format = ImageFormat.fromContentType(e.contentType)
                .orElseThrow(() -> new IllegalStateException("Tipo de imagen desconocido en la base de datos: " + e.contentType));
        return Photo.restore(new PhotoId(e.id), e.ownerId, e.storageKey, format, e.sizeBytes,
                e.width, e.height, e.createdAt, e.deletedAt);
    }

    private static PhotoJpaEntity toEntity(Photo photo) {
        PhotoJpaEntity e = new PhotoJpaEntity();
        e.id = photo.id().value();
        e.ownerId = photo.ownerId();
        e.storageKey = photo.storageKey();
        e.contentType = photo.format().contentType();
        e.sizeBytes = photo.sizeBytes();
        e.width = photo.width();
        e.height = photo.height();
        e.createdAt = photo.createdAt();
        e.deletedAt = photo.deletedAt();
        return e;
    }
}
