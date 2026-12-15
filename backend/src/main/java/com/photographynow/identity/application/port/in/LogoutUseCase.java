package com.photographynow.identity.application.port.in;

/** Cerrar la sesión de un dispositivo: su token de refresco deja de valer. */
public interface LogoutUseCase {

    /** Es idempotente: cerrar una sesión que ya estaba cerrada, o que no existe, no es un error. */
    void logout(String refreshToken);
}
