package com.photographynow.photos.application.port.out;

import com.photographynow.photos.domain.ImageInfo;

public interface ImageInspector {

    /**
     * Averigua el formato y las dimensiones mirando el contenido, nunca el nombre ni el tipo que declare el cliente.
     *
     * @throws com.photographynow.photos.domain.UnsupportedImageException si no es un JPEG o PNG válido
     */
    ImageInfo inspect(byte[] content);
}
