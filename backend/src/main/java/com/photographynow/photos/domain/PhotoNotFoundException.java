package com.photographynow.photos.domain;

/**
 * La foto no existe, está borrada o no es tuya. Se responde igual en los tres casos:
 * así nadie puede averiguar qué identificadores de fotos ajenas existen.
 */
public class PhotoNotFoundException extends RuntimeException {

    public PhotoNotFoundException(PhotoId id) {
        super("No existe la foto " + id);
    }
}
