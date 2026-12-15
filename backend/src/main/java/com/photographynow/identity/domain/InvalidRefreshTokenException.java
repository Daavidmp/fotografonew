package com.photographynow.identity.domain;

/**
 * El token de refresco no sirve: no existe, ha caducado, ya se usó o fue revocado.
 * Siempre el mismo mensaje, para no dar pistas a quien lo esté probando.
 */
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("La sesión ha caducado. Inicia sesión de nuevo");
    }
}
