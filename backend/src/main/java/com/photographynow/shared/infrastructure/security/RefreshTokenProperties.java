package com.photographynow.shared.infrastructure.security;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param ttl vida del token de refresco: lo que dura una sesión abierta sin volver a escribir la contraseña */
@Validated
@ConfigurationProperties(prefix = "app.security.refresh-token")
public record RefreshTokenProperties(@NotNull Duration ttl) {
}
