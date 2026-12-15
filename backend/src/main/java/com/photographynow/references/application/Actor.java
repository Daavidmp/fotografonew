package com.photographynow.references.application;

import java.util.Objects;
import java.util.UUID;

/**
 * Quién hace la petición. Lo construye el adaptador web a partir del token; este contexto solo necesita
 * saber si es del equipo que gestiona referencias (instructor o administrador).
 */
public record Actor(UUID userId, boolean staff) {

    public Actor {
        Objects.requireNonNull(userId);
    }
}
