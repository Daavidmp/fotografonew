package com.photographynow.photos.domain;

import java.util.Objects;

/**
 * Lo que se sabe de una imagen una vez inspeccionada.
 * El límite de píxeles protege al servidor de imágenes diminutas en bytes pero enormes al descomprimirse.
 */
public record ImageInfo(ImageFormat format, int width, int height) {

    public static final long MAX_PIXELS = 100_000_000L;   // 100 megapíxeles

    public ImageInfo {
        Objects.requireNonNull(format, "El formato es obligatorio");
        if (width <= 0 || height <= 0) {
            throw new UnsupportedImageException("La imagen no tiene dimensiones válidas");
        }
        if ((long) width * height > MAX_PIXELS) {
            throw new UnsupportedImageException("La imagen tiene demasiados píxeles");
        }
    }
}
