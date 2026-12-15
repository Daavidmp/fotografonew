package com.photographynow.shared.infrastructure.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración de los tokens que firma esta propia aplicación (HS256).
 *
 * @param secret         clave en Base64, de al menos 32 bytes. Se genera con {@code openssl rand -base64 32}
 *                       y en producción viene de la variable de entorno {@code JWT_SECRET}; nunca se commitea.
 * @param issuer         quién emite el token; el validador rechaza tokens de otro emisor
 * @param accessTokenTtl vida del token de acceso
 */
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(@NotBlank String secret, @NotBlank String issuer, @NotNull Duration accessTokenTtl) {
}
