package com.photographynow.photos.domain;

public class PhotoTooLargeException extends RuntimeException {

    public PhotoTooLargeException(long maxBytes) {
        super("La foto supera el máximo de " + (maxBytes / (1024 * 1024)) + " MB");
    }
}
