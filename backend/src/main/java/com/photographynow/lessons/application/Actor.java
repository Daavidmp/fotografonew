package com.photographynow.lessons.application;

import java.util.Objects;
import java.util.UUID;

/**
 * Quién hace la petición y qué puede hacer. Lo construye el adaptador web a partir del token;
 * este contexto solo distingue si es instructora o administradora.
 */
public record Actor(UUID userId, boolean instructor, boolean admin) {

    public Actor {
        Objects.requireNonNull(userId);
    }

    public boolean canManage() {
        return instructor || admin;
    }
}
