package com.photographynow.identity.infrastructure.adapter.in.web;

import com.photographynow.identity.application.Session;
import java.time.Instant;

/**
 * Respuesta del login y de la renovación.
 * El cliente envía {@code accessToken} en {@code Authorization: Bearer ...} y guarda {@code refreshToken}
 * (en el llavero seguro del dispositivo) para pedir una sesión nueva cuando el de acceso caduque.
 * El token de refresco es de un solo uso: cada renovación entrega uno nuevo y hay que sustituir el anterior.
 */
record TokenResponse(String accessToken, String tokenType, Instant expiresAt,
                     String refreshToken, Instant refreshTokenExpiresAt) {

    static TokenResponse from(Session session) {
        return new TokenResponse(session.accessToken().value(), "Bearer", session.accessToken().expiresAt(),
                session.refreshToken(), session.refreshTokenExpiresAt());
    }
}
