package com.photographynow.photos.application.port.in;

import com.photographynow.photos.application.PhotoFile;
import java.util.Optional;

/** Abre el archivo de un enlace firmado. Vacío si la firma no vale, si caducó o si el archivo ya no existe. */
public interface DownloadPhotoFileUseCase {

    Optional<PhotoFile> open(String key, long expiresAtEpochSecond, String signature);
}
