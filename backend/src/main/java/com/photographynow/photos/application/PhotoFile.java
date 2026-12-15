package com.photographynow.photos.application;

/** El contenido de una foto tal como se guardó, con su tipo para servirla. */
public record PhotoFile(byte[] content, String contentType) {
}
