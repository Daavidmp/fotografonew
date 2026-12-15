package com.photographynow.identity.infrastructure.adapter.out.security;

import com.photographynow.identity.application.port.out.SessionPolicy;
import com.photographynow.shared.infrastructure.security.RefreshTokenProperties;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Las duraciones salen de {@code application.yml}, no del código. */
@Component
class ConfiguredSessionPolicy implements SessionPolicy {

    private final RefreshTokenProperties properties;

    ConfiguredSessionPolicy(RefreshTokenProperties properties) {
        this.properties = properties;
    }

    @Override
    public Duration refreshTokenLifetime() {
        return properties.ttl();
    }
}
