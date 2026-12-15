package com.photographynow.chat.application;

import java.time.Instant;

/** Enlace temporal para ver la foto adjunta a un mensaje. */
public record PhotoLink(String url, Instant expiresAt) {
}
