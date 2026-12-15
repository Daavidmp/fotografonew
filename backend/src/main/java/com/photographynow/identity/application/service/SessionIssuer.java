package com.photographynow.identity.application.service;

import com.photographynow.identity.application.AccessToken;
import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.out.RefreshTokenCodec;
import com.photographynow.identity.application.port.out.SaveRefreshTokenPort;
import com.photographynow.identity.application.port.out.SessionPolicy;
import com.photographynow.identity.application.port.out.TokenIssuer;
import com.photographynow.identity.domain.RefreshToken;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Abre una sesión: token de acceso + token de refresco nuevo (cuya huella se guarda).
 * Lo comparten el inicio de sesión y la renovación, para que ambos entreguen exactamente lo mismo.
 */
@Component
class SessionIssuer {

    private final TokenIssuer tokenIssuer;
    private final RefreshTokenCodec codec;
    private final SaveRefreshTokenPort saveRefreshToken;
    private final SessionPolicy policy;
    private final Clock clock;

    SessionIssuer(TokenIssuer tokenIssuer, RefreshTokenCodec codec, SaveRefreshTokenPort saveRefreshToken,
                  SessionPolicy policy, Clock clock) {
        this.tokenIssuer = tokenIssuer;
        this.codec = codec;
        this.saveRefreshToken = saveRefreshToken;
        this.policy = policy;
        this.clock = clock;
    }

    Session open(User user, String userAgent) {
        AccessToken accessToken = tokenIssuer.issueFor(user);

        String rawRefreshToken = codec.generate();
        Instant now = clock.instant();
        RefreshToken stored = saveRefreshToken.save(RefreshToken.issue(
                user.id(), codec.hash(rawRefreshToken), userAgent, now, policy.refreshTokenLifetime()));

        return new Session(accessToken, rawRefreshToken, stored.expiresAt());
    }
}
