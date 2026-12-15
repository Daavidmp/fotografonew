package com.photographynow.references.application;

import java.time.Instant;

/** Enlace temporal para ver la foto de un intento. */
public record PhotoLink(String url, Instant expiresAt) {
}
