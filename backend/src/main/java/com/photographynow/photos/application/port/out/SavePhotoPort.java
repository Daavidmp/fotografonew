package com.photographynow.photos.application.port.out;

import com.photographynow.photos.domain.Photo;

public interface SavePhotoPort {

    Photo save(Photo photo);
}
