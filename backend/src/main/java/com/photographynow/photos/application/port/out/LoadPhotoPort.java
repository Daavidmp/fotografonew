package com.photographynow.photos.application.port.out;

import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import java.util.Optional;

public interface LoadPhotoPort {

    /** Devuelve también las fotos borradas: decidir qué se le enseña a cada cual es cosa del caso de uso. */
    Optional<Photo> findById(PhotoId id);
}
