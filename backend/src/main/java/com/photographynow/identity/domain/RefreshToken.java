package com.photographynow.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Credencial de larga duración que permite pedir un token de acceso nuevo sin volver a escribir la contraseña.
 * <p>
 * De cada token solo se conserva su huella ({@code tokenHash}): si alguien leyera la base de datos,
 * no podría usar ninguno. Es de un solo uso: al canjearlo se revoca y se entrega otro (rotación).
 */
public final class RefreshToken {

    private static final int MAX_USER_AGENT_LENGTH = 300;

    private final UUID id;
    private final UserId userId;
    private final String tokenHash;
    private final String userAgent;
    private final Instant createdAt;
    private final Instant expiresAt;
    private final Instant revokedAt;

    private RefreshToken(UUID id, UserId userId, String tokenHash, String userAgent,
                         Instant createdAt, Instant expiresAt, Instant revokedAt) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.userAgent = userAgent;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.revokedAt = revokedAt;
    }

    public static RefreshToken issue(UserId userId, String tokenHash, String userAgent, Instant now, Duration lifetime) {
        if (lifetime.isNegative() || lifetime.isZero()) {
            throw new IllegalArgumentException("La vida del token debe ser positiva");
        }
        return new RefreshToken(UUID.randomUUID(), userId, tokenHash, truncate(userAgent), now, now.plus(lifetime), null);
    }

    public static RefreshToken restore(UUID id, UserId userId, String tokenHash, String userAgent,
                                       Instant createdAt, Instant expiresAt, Instant revokedAt) {
        return new RefreshToken(id, userId, tokenHash, userAgent, createdAt, expiresAt, revokedAt);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    private static String truncate(String userAgent) {
        if (userAgent == null) {
            return null;
        }
        return userAgent.length() <= MAX_USER_AGENT_LENGTH ? userAgent : userAgent.substring(0, MAX_USER_AGENT_LENGTH);
    }

    public UUID id() { return id; }
    public UserId userId() { return userId; }
    public String tokenHash() { return tokenHash; }
    public String userAgent() { return userAgent; }
    public Instant createdAt() { return createdAt; }
    public Instant expiresAt() { return expiresAt; }
    public Instant revokedAt() { return revokedAt; }
}
