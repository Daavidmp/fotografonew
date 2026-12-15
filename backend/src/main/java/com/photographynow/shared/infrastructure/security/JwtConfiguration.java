package com.photographynow.shared.infrastructure.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Firma y verifica tokens con una clave simétrica (HS256) que solo conoce esta aplicación. */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, RefreshTokenProperties.class})
class JwtConfiguration {

    private static final int MIN_KEY_BYTES = 32;

    @Bean
    SecretKey jwtSecretKey(JwtProperties properties) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(properties.secret());
        } catch (IllegalArgumentException standard) {
            // Algunos alojamientos generan la clave en Base64 para URL (con - y _ en vez de + y /).
            try {
                key = Base64.getUrlDecoder().decode(properties.secret());
            } catch (IllegalArgumentException urlSafe) {
                throw new IllegalStateException("app.security.jwt.secret no es Base64 válido", standard);
            }
        }
        if (key.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "app.security.jwt.secret debe tener al menos " + MIN_KEY_BYTES + " bytes (genera uno con: openssl rand -base64 32)");
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }
}
