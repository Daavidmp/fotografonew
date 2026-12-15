package com.photographynow.corrections.application;

import java.time.Instant;

/** Enlace temporal para ver la foto de una corrección. */
public record PhotoLink(String url, Instant expiresAt) {
}
