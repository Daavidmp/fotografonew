package com.photographynow.photos.application;

import com.photographynow.photos.domain.Photo;

/** Una foto junto con el enlace temporal para verla. */
public record PhotoView(Photo photo, SignedUrl url) {
}
