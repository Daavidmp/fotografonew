package com.photographynow.identity.application.port.out;

import com.photographynow.identity.domain.RawPassword;

public interface PasswordHasher {

    String hash(RawPassword password);

    /** Recibe un {@code String} y no un {@link RawPassword}: al iniciar sesión no se aplica la política de contraseñas. */
    boolean matches(String rawPassword, String hash);
}
