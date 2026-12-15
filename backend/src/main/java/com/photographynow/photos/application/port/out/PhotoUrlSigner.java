package com.photographynow.photos.application.port.out;

import com.photographynow.photos.application.SignedUrl;

/** Genera enlaces temporales de lectura: el almacén es privado y nunca se sirve en abierto. */
public interface PhotoUrlSigner {

    SignedUrl signedReadUrl(String key);
}
