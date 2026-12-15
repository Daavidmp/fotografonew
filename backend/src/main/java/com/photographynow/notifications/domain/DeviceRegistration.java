package com.photographynow.notifications.domain;

import java.util.UUID;

/** Alta de un dispositivo para un usuario: el token ya viene normalizado (sin espacios alrededor) y validado. */
public record DeviceRegistration(UUID userId, DevicePlatform platform, String token) {

    public static final int MAX_TOKEN_LENGTH = 4096;
    /** Tope por usuario: al pasarse se descartan los más antiguos. */
    public static final int MAX_TOKENS_PER_USER = 20;

    public DeviceRegistration {
        if (userId == null) {
            throw new InvalidDeviceException("Falta el usuario");
        }
        if (platform == null) {
            throw new InvalidDeviceException("La plataforma debe ser IOS, ANDROID o WEB");
        }
        token = token == null ? "" : token.strip();
        if (token.isEmpty()) {
            throw new InvalidDeviceException("El token no puede estar vacío");
        }
        if (token.length() > MAX_TOKEN_LENGTH) {
            throw new InvalidDeviceException("El token no puede pasar de " + MAX_TOKEN_LENGTH + " caracteres");
        }
    }
}
