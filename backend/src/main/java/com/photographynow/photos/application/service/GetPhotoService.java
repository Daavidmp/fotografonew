package com.photographynow.photos.application.service;

import com.photographynow.photos.application.PhotoView;
import com.photographynow.photos.application.port.in.GetPhotoUseCase;
import com.photographynow.photos.application.port.out.LoadPhotoPort;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import com.photographynow.photos.domain.PhotoNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetPhotoService implements GetPhotoUseCase {

    private final LoadPhotoPort loadPhoto;
    private final PhotoUrlSigner urlSigner;

    GetPhotoService(LoadPhotoPort loadPhoto, PhotoUrlSigner urlSigner) {
        this.loadPhoto = loadPhoto;
        this.urlSigner = urlSigner;
    }

    @Override
    public PhotoView get(UUID requesterId, PhotoId photoId) {
        Photo photo = loadPhoto.findById(photoId)
                .filter(p -> !p.isDeleted() && p.isOwnedBy(requesterId))
                .orElseThrow(() -> new PhotoNotFoundException(photoId));
        return new PhotoView(photo, urlSigner.signedReadUrl(photo.storageKey()));
    }
}
