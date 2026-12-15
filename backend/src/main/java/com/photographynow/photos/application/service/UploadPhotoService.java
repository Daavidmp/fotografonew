package com.photographynow.photos.application.service;

import com.photographynow.photos.application.port.in.UploadPhotoUseCase;
import com.photographynow.photos.application.port.out.ImageInspector;
import com.photographynow.photos.application.port.out.PhotoFileStore;
import com.photographynow.photos.application.port.out.SavePhotoPort;
import com.photographynow.photos.domain.ImageInfo;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.UnsupportedImageException;
import java.time.Clock;
import org.springframework.stereotype.Service;

/**
 * No lleva {@code @Transactional} a propósito: subir un archivo a la nube puede tardar segundos y no debe
 * mantener una conexión de base de datos ocupada. El orden es archivo primero y fila después; si guardar la fila
 * falla, se retira el archivo para no dejar basura.
 */
@Service
class UploadPhotoService implements UploadPhotoUseCase {

    private final ImageInspector imageInspector;
    private final PhotoFileStore fileStore;
    private final SavePhotoPort savePhoto;
    private final Clock clock;

    UploadPhotoService(ImageInspector imageInspector, PhotoFileStore fileStore, SavePhotoPort savePhoto, Clock clock) {
        this.imageInspector = imageInspector;
        this.fileStore = fileStore;
        this.savePhoto = savePhoto;
        this.clock = clock;
    }

    @Override
    public Photo upload(Command command) {
        byte[] content = command.content();
        if (content == null) {
            throw new UnsupportedImageException("El archivo está vacío");
        }
        Photo.requireAcceptableSize(content.length);          // antes de decodificar nada

        ImageInfo image = imageInspector.inspect(content);
        Photo photo = Photo.upload(command.ownerId(), image, content.length, clock.instant());

        fileStore.put(photo.storageKey(), content, photo.format().contentType());
        try {
            return savePhoto.save(photo);
        } catch (RuntimeException failure) {
            discardFile(photo.storageKey());
            throw failure;
        }
    }

    private void discardFile(String key) {
        try {
            fileStore.delete(key);
        } catch (RuntimeException ignored) {
            // Se conserva el error original; un archivo huérfano lo recogerá una limpieza periódica.
        }
    }
}
