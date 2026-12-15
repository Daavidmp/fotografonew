package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.UserId;
import java.time.Instant;

public interface RevokeRefreshTokenPort {

    /**
     * Revoca el token solo si sigue vigente, en una única operación atómica.
     *
     * @return {@code true} si <b>esta</b> llamada lo revocó. Si dos peticiones intentan canjear el mismo token
     *         a la vez, solo una recibe {@code true}: es lo que impide que un token se use dos veces.
     */
    boolean revokeIfActive(String tokenHash, Instant at);

    /** Cierra todas las sesiones de una persona (se usa cuando se sospecha que un token ha sido robado). */
    void revokeAllActiveOf(UserId userId, Instant at);
}
