package com.photographynow.photos.application.port.out;

import com.photographynow.photos.application.SignedUrl;

/** Genera enlaces temporales de lectura: el almacén es privado y nunca se sirve en abierto. */
public interface PhotoUrlSigner {

    SignedUrl signedReadUrl(String key);

    /**
     * Si un enlace que sirve esta propia aplicación sigue siendo bueno: firma correcta y sin caducar.
     * Un almacén que sirve sus propios enlaces (S3) responde siempre que no, porque esos los comprueba él.
     */
    boolean verifies(String key, long expiresAtEpochSecond, String signature);
}
