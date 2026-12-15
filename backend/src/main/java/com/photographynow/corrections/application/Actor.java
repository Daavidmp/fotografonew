package com.photographynow.corrections.application;

import java.util.Objects;
import java.util.UUID;

/**
 * Quién hace la petición y qué puede hacer. Lo construye el adaptador web a partir del token;
 * este contexto no conoce los roles del contexto de identidad, solo si es corrector o administrador.
 */
public record Actor(UUID userId, boolean corrector, boolean admin) {

    public Actor {
        Objects.requireNonNull(userId);
    }

    public boolean canCorrect() {
        return corrector || admin;
    }
}
