package com.photographynow.photos.application.service;

import com.photographynow.photos.application.PhotoSummary;
import com.photographynow.photos.application.SignedUrl;
import com.photographynow.photos.application.port.in.PhotoLookupUseCase;
import com.photographynow.photos.application.port.out.LoadPhotoPort;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class PhotoLookupService implements PhotoLookupUseCase {

    private final LoadPhotoPort loadPhoto;
    private final PhotoUrlSigner urlSigner;

    PhotoLookupService(LoadPhotoPort loadPhoto, PhotoUrlSigner urlSigner) {
        this.loadPhoto = loadPhoto;
        this.urlSigner = urlSigner;
    }

    @Override
    public Optional<PhotoSummary> findActive(PhotoId id) {
        return loadPhoto.findById(id).filter(photo -> !photo.isDeleted()).map(PhotoLookupService::summary);
    }

    @Override
    public Optional<SignedUrl> findSignedUrl(PhotoId id) {
        return loadPhoto.findById(id).filter(photo -> !photo.isDeleted())
                .map(photo -> urlSigner.signedReadUrl(photo.storageKey()));
    }

    private static PhotoSummary summary(Photo photo) {
        return new PhotoSummary(photo.id(), photo.ownerId(), photo.width(), photo.height());
    }
}
