package com.photographynow.photos.application;

import java.time.Instant;

/** Enlace temporal para ver un archivo privado. Caduca solo; no hay que revocarlo. */
public record SignedUrl(String value, Instant expiresAt) {
}
