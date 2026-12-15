package com.photographynow.photos.infrastructure.adapter.out.storage.database;

import com.photographynow.photos.application.SignedUrl;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Enlaces temporales a {@code /api/files} firmados con HMAC-SHA256 sobre la clave y la caducidad, como hace S3.
 * La clave de firma se deriva del secreto de la aplicación con un prefijo propio, para que no sirva para nada más.
 * El enlace es absoluto ({@code app.public-url}) porque la web puede vivir en otro dominio que el backend.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "database")
class DatabasePhotoUrlSigner implements PhotoUrlSigner {

    static final String PATH = "/api/files";
    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec signingKey;
    private final String publicUrl;
    private final Duration ttl;
    private final Clock clock;

    DatabasePhotoUrlSigner(@Value("${app.security.jwt.secret}") String applicationSecret,
                           @Value("${app.public-url:}") String publicUrl,
                           @Value("${app.storage.s3.url-ttl:10m}") Duration ttl,
                           Clock clock) {
        this.signingKey = new SecretKeySpec(derive(applicationSecret), ALGORITHM);
        this.publicUrl = publicUrl.replaceAll("/+$", "");
        this.ttl = ttl;
        this.clock = clock;
    }

    @Override
    public SignedUrl signedReadUrl(String key) {
        Instant expiresAt = clock.instant().plus(ttl);
        long expires = expiresAt.getEpochSecond();
        String url = publicUrl + PATH
                + "?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                + "&expires=" + expires
                + "&signature=" + sign(key, expires);
        return new SignedUrl(url, expiresAt);
    }

    @Override
    public boolean verifies(String key, long expiresAtEpochSecond, String signature) {
        if (key == null || signature == null || clock.instant().getEpochSecond() > expiresAtEpochSecond) {
            return false;
        }
        // Comparación en tiempo constante: no se puede adivinar la firma midiendo cuánto tarda en fallar.
        return MessageDigest.isEqual(
                sign(key, expiresAtEpochSecond).getBytes(StandardCharsets.US_ASCII),
                signature.getBytes(StandardCharsets.US_ASCII));
    }

    private String sign(String key, long expires) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(signingKey);
            byte[] digest = mac.doFinal((key + "\n" + expires).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el enlace", e);
        }
    }

    private static byte[] derive(String applicationSecret) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(("photo-files:" + applicationSecret).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
