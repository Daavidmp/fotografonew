package com.photographynow.identity.infrastructure.adapter.out.persistence;

import com.photographynow.identity.application.port.out.LoadRefreshTokenPort;
import com.photographynow.identity.application.port.out.RevokeRefreshTokenPort;
import com.photographynow.identity.application.port.out.SaveRefreshTokenPort;
import com.photographynow.identity.domain.RefreshToken;
import com.photographynow.identity.domain.UserId;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implementa los puertos de tokens de refresco con JPA sobre PostgreSQL. */
@Component
class RefreshTokenPersistenceAdapter implements SaveRefreshTokenPort, LoadRefreshTokenPort, RevokeRefreshTokenPort {

    private final RefreshTokenJpaRepository repository;

    RefreshTokenPersistenceAdapter(RefreshTokenJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        return toDomain(repository.save(toEntity(token)));
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(RefreshTokenPersistenceAdapter::toDomain);
    }

    @Override
    public boolean revokeIfActive(String tokenHash, Instant at) {
        return repository.revokeActiveByHash(tokenHash, at) == 1;
    }

    @Override
    public void revokeAllActiveOf(UserId userId, Instant at) {
        repository.revokeAllActiveOfUser(userId.value(), at);
    }

    private static RefreshToken toDomain(RefreshTokenJpaEntity e) {
        return RefreshToken.restore(e.id, new UserId(e.userId), e.tokenHash, e.userAgent, e.createdAt, e.expiresAt, e.revokedAt);
    }

    private static RefreshTokenJpaEntity toEntity(RefreshToken token) {
        RefreshTokenJpaEntity e = new RefreshTokenJpaEntity();
        e.id = token.id();
        e.userId = token.userId().value();
        e.tokenHash = token.tokenHash();
        e.userAgent = token.userAgent();
        e.createdAt = token.createdAt();
        e.expiresAt = token.expiresAt();
        e.revokedAt = token.revokedAt();
        return e;
    }
}
