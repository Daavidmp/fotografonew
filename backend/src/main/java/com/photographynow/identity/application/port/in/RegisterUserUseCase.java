package com.photographynow.identity.application.port.in;

import com.photographynow.identity.domain.ExperienceLevel;
import com.photographynow.identity.domain.User;

/** Crear una cuenta nueva con correo y contraseña. */
public interface RegisterUserUseCase {

    User register(Command command);

    /** {@code experienceLevel} es opcional: si no llega, se asume "principiante". */
    record Command(String email, String password, String displayName, ExperienceLevel experienceLevel) {
    }
}
