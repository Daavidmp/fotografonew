package com.photographynow.photos.domain;

/** El archivo no es una imagen que podamos aceptar (otro formato, corrupta o desproporcionada). */
public class UnsupportedImageException extends RuntimeException {

    public UnsupportedImageException(String message) {
        super(message);
    }
}
