package com.photographynow.identity.application.port.in;

import com.photographynow.identity.application.Session;

/** Cambiar un token de refresco por una sesión nueva (token de acceso y token de refresco nuevos). */
public interface RefreshSessionUseCase {

    Session refresh(Command command);

    record Command(String refreshToken, String userAgent) {
    }
}
