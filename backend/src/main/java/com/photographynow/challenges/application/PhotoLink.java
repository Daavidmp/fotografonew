package com.photographynow.challenges.application;

import java.time.Instant;

/** Enlace temporal para ver la foto de un envío. */
public record PhotoLink(String url, Instant expiresAt) {
}
