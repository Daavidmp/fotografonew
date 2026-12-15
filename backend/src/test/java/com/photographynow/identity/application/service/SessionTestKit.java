package com.photographynow.identity.application.service;

import com.photographynow.identity.domain.Email;
import com.photographynow.identity.domain.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Piezas en memoria que comparten los tests de login, renovación y cierre de sesión,
 * con un reloj que se puede adelantar.
 */
class SessionTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");
    static final Duration REFRESH_LIFETIME = Duration.ofDays(30);

    final InMemoryUsers users = new InMemoryUsers();
    final InMemoryRefreshTokens refreshTokens = new InMemoryRefreshTokens();
    final FakePasswordHasher hasher = new FakePasswordHasher();
    final FakeRefreshTokenCodec codec = new FakeRefreshTokenCodec();
    final MutableClock clock = new MutableClock(START);
    final SessionIssuer sessionIssuer =
            new SessionIssuer(new FakeTokenIssuer(), codec, refreshTokens, () -> REFRESH_LIFETIME, clock);

    final AuthenticateUserService authenticate = new AuthenticateUserService(users, users, hasher, sessionIssuer, clock);
    final RefreshSessionService refresh = new RefreshSessionService(refreshTokens, refreshTokens, users, codec, sessionIssuer, clock);
    final LogoutService logout = new LogoutService(refreshTokens, codec, clock);

    /** Crea a Ana, con contraseña "clave-segura-1". */
    User registerAna() {
        return users.save(User.register(new Email("ana@mail.com"), "hashed:clave-segura-1", "Ana", null, START.minusSeconds(3600)));
    }

    /** Reloj de pruebas que puede avanzar. */
    static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
