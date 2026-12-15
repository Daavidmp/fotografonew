package com.photographynow.photos.application.service;

import com.photographynow.photos.application.PhotoFile;
import com.photographynow.photos.application.port.in.DownloadPhotoFileUseCase;
import com.photographynow.photos.application.port.out.PhotoFileStore;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** El enlace firmado es la autorización: quien lo tiene puede ver ese archivo hasta que caduque, igual que en S3. */
@Service
class DownloadPhotoFileService implements DownloadPhotoFileUseCase {

    private final PhotoUrlSigner signer;
    private final PhotoFileStore store;

    DownloadPhotoFileService(PhotoUrlSigner signer, PhotoFileStore store) {
        this.signer = signer;
        this.store = store;
    }

    @Override
    public Optional<PhotoFile> open(String key, long expiresAtEpochSecond, String signature) {
        if (!signer.verifies(key, expiresAtEpochSecond, signature)) {
            return Optional.empty();
        }
        return store.read(key);
    }
}
