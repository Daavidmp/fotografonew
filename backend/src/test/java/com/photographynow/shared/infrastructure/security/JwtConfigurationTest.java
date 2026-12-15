package com.photographynow.shared.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtConfigurationTest {

    private final JwtConfiguration configuration = new JwtConfiguration();

    private static JwtProperties secret(String value) {
        return new JwtProperties(value, "photography-now", Duration.ofMinutes(30));
    }

    @Test
    void acepta_una_clave_en_base64_normal() {
        assertThat(configuration.jwtSecretKey(secret("qHiu60KLG7DOcfcNzooWmIBQqE5Oxx5TwKdCOxBUTdE=")).getEncoded())
                .hasSize(32);
    }

    @Test
    void acepta_una_clave_en_base64_para_url_como_las_que_generan_algunos_alojamientos() {
        assertThat(configuration.jwtSecretKey(secret("_-_-qHiu60KLG7DOcfcNzooWmIBQqE5Oxx5TwKdCOxBU")).getEncoded())
                .hasSize(33);
    }

    @Test
    void rechaza_una_clave_que_no_es_base64() {
        assertThatThrownBy(() -> configuration.jwtSecretKey(secret("esto no es base64!")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rechaza_una_clave_corta() {
        assertThatThrownBy(() -> configuration.jwtSecretKey(secret("c2hvcnQ=")))
                .isInstanceOf(IllegalStateException.class);
    }
}
