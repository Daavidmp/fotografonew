package com.photographynow.identity.application.service;

import com.photographynow.identity.application.Session;
import com.photographynow.identity.application.port.in.RefreshSessionUseCase;
import com.photographynow.identity.application.port.out.LoadRefreshTokenPort;
import com.photographynow.identity.application.port.out.LoadUserPort;
import com.photographynow.identity.application.port.out.RefreshTokenCodec;
import com.photographynow.identity.application.port.out.RevokeRefreshTokenPort;
import com.photographynow.identity.domain.InvalidRefreshTokenException;
import com.photographynow.identity.domain.RefreshToken;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Canjea un token de refresco por una sesión nueva y lo rota: el token usado queda revocado.
 *
 * {@code noRollbackFor}: cuando se detecta un token reutilizado se cierran todas las sesiones de la persona
 * y se lanza una excepción. Sin esta opción, la excepción desharía justo ese cierre.
 */
@Service
@Transactional(noRollbackFor = InvalidRefreshTokenException.class)
class RefreshSessionService implements RefreshSessionUseCase {

    private final LoadRefreshTokenPort loadRefreshToken;
    private final RevokeRefreshTokenPort revokeRefreshToken;
    private final LoadUserPort loadUser;
    private final RefreshTokenCodec codec;
    private final SessionIssuer sessionIssuer;
    private final Clock clock;

    RefreshSessionService(LoadRefreshTokenPort loadRefreshToken, RevokeRefreshTokenPort revokeRefreshToken,
                          LoadUserPort loadUser, RefreshTokenCodec codec, SessionIssuer sessionIssuer, Clock clock) {
        this.loadRefreshToken = loadRefreshToken;
        this.revokeRefreshToken = revokeRefreshToken;
        this.loadUser = loadUser;
        this.codec = codec;
        this.sessionIssuer = sessionIssuer;
        this.clock = clock;
    }

    @Override
    public Session refresh(Command command) {
        if (command.refreshToken() == null || command.refreshToken().isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        Instant now = clock.instant();
        String hash = codec.hash(command.refreshToken());

        RefreshToken token = loadRefreshToken.findByHash(hash).orElseThrow(InvalidRefreshTokenException::new);

        if (token.isRevoked()) {
            // Un token ya usado vuelve a presentarse: o lo ha robado alguien o hay un cliente roto.
            // Por seguridad se cierran todas las sesiones de esa persona.
            revokeRefreshToken.revokeAllActiveOf(token.userId(), now);
            throw new InvalidRefreshTokenException();
        }
        if (token.isExpired(now)) {
            throw new InvalidRefreshTokenException();
        }

        // Atómico: si dos peticiones canjean el mismo token a la vez, solo una pasa de aquí.
        if (!revokeRefreshToken.revokeIfActive(hash, now)) {
            throw new InvalidRefreshTokenException();
        }

        User user = loadUser.findById(token.userId()).filter(User::canLogin).orElse(null);
        if (user == null) {
            revokeRefreshToken.revokeAllActiveOf(token.userId(), now);   // cuenta suspendida o borrada
            throw new InvalidRefreshTokenException();
        }

        return sessionIssuer.open(user, command.userAgent());
    }
}
