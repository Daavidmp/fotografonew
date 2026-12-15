package com.photographynow.identity.application.port.in;

import com.photographynow.identity.domain.Role;

/** Conceder un rol (corrector, instructor, admin) a una persona. */
public interface GrantRoleUseCase {

    /**
     * Es idempotente: si ya tenía el rol, no pasa nada.
     *
     * @throws com.photographynow.identity.domain.UserNotFoundException si no hay ninguna cuenta con ese correo
     */
    void grant(Command command);

    record Command(String email, Role role) {
    }
}
