package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.out.LoadRefreshTokenPort;
import com.photographynow.identity.application.port.out.RevokeRefreshTokenPort;
import com.photographynow.identity.application.port.out.SaveRefreshTokenPort;
import com.photographynow.identity.domain.RefreshToken;
import com.photographynow.identity.domain.UserId;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Almacén de tokens de refresco en memoria, con la misma semántica que el real. */
class InMemoryRefreshTokens implements SaveRefreshTokenPort, LoadRefreshTokenPort, RevokeRefreshTokenPort {

    private final Map<String, RefreshToken> byHash = new LinkedHashMap<>();

    @Override
    public RefreshToken save(RefreshToken token) {
        byHash.put(token.tokenHash(), token);
        return token;
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return Optional.ofNullable(byHash.get(tokenHash));
    }

    @Override
    public boolean revokeIfActive(String tokenHash, Instant at) {
        RefreshToken token = byHash.get(tokenHash);
        if (token == null || token.isRevoked()) {
            return false;
        }
        byHash.put(tokenHash, revoked(token, at));
        return true;
    }

    @Override
    public void revokeAllActiveOf(UserId userId, Instant at) {
        byHash.replaceAll((hash, token) -> token.userId().equals(userId) && !token.isRevoked() ? revoked(token, at) : token);
    }

    List<RefreshToken> all() {
        return List.copyOf(byHash.values());
    }

    long activeCountOf(UserId userId) {
        return byHash.values().stream().filter(t -> t.userId().equals(userId) && !t.isRevoked()).count();
    }

    private static RefreshToken revoked(RefreshToken t, Instant at) {
        return RefreshToken.restore(t.id(), t.userId(), t.tokenHash(), t.userAgent(), t.createdAt(), t.expiresAt(), at);
    }
}
