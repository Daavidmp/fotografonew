package com.photographynow.identity.application;

import java.time.Instant;

/** Credencial de acceso que recibe el cliente tras iniciar sesión. */
public record AccessToken(String value, Instant expiresAt) {
}
