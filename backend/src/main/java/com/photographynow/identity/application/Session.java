package com.photographynow.identity.application;

import java.time.Instant;

/**
 * Lo que recibe el cliente al iniciar sesión o al renovarla: un token de acceso corto para llamar a la API
 * y un token de refresco largo, de un solo uso, para conseguir el siguiente.
 *
 * @param refreshToken el valor en claro. Es la única vez que existe: en la base de datos solo queda su huella
 */
public record Session(AccessToken accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
}
