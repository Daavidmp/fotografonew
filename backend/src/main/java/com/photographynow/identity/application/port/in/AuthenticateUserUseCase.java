package com.photographynow.identity.application.port.in;

import com.photographynow.identity.application.Session;

/** Iniciar sesión con correo y contraseña. */
public interface AuthenticateUserUseCase {

    Session authenticate(Command command);

    /** {@code userAgent} es opcional: sirve para saber desde qué dispositivo se abrió cada sesión. */
    record Command(String email, String password, String userAgent) {
    }
}
