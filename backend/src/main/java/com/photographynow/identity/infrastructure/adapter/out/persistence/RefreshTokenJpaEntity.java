package com.photographynow.identity.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de la tabla {@code refresh_tokens}. Solo la conoce este adaptador. */
@Entity
@Table(name = "refresh_tokens")
class RefreshTokenJpaEntity {

    @Id
    UUID id;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(name = "token_hash", nullable = false)
    String tokenHash;

    @Column(name = "user_agent")
    String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    Instant expiresAt;

    @Column(name = "revoked_at")
    Instant revokedAt;

    protected RefreshTokenJpaEntity() {
        // lo exige JPA
    }
}
