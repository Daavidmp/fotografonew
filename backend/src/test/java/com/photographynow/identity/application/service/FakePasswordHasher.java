package com.photographynow.identity.application.service;

import com.photographynow.identity.application.port.out.PasswordHasher;
import com.photographynow.identity.domain.RawPassword;

/** "Cifrado" trivial y rápido: lo justo para distinguir una contraseña correcta de una incorrecta. */
class FakePasswordHasher implements PasswordHasher {

    private static final String PREFIX = "hashed:";

    int matchChecks = 0;

    @Override
    public String hash(RawPassword password) {
        return PREFIX + password.value();
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        matchChecks++;
        return hash.equals(PREFIX + rawPassword);
    }
}
