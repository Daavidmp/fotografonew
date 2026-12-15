package com.photographynow.identity.infrastructure.adapter.out.security;

import com.photographynow.identity.application.port.out.PasswordHasher;
import com.photographynow.identity.domain.RawPassword;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/** Cifra contraseñas con BCrypt (coste 12). Cada hash lleva su propia sal. */
@Component
class BcryptPasswordHasher implements PasswordHasher {

    private static final int COST = 12;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(COST);

    @Override
    public String hash(RawPassword password) {
        return encoder.encode(password.value());
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return encoder.matches(rawPassword, hash);
    }
}
