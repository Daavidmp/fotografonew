package com.photographynow.bookings.application;

import java.util.Objects;
import java.util.UUID;

/**
 * Quién hace la petición. Lo construye el adaptador web a partir del token; este contexto no conoce los roles de
 * identidad, solo si es del equipo (corrector, instructor o administrador) y si es administrador.
 */
public record Actor(UUID userId, boolean staff, boolean admin) {

    public Actor {
        Objects.requireNonNull(userId);
    }
}
