package com.photographynow.photos.infrastructure.adapter.out.storage.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DatabasePhotoUrlSignerTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final String SECRET = "qHiu60KLG7DOcfcNzooWmIBQqE5Oxx5TwKdCOxBUTdE=";

    private static DatabasePhotoUrlSigner signerAt(Instant now, String secret) {
        return new DatabasePhotoUrlSigner(secret, "https://api.example.com/", Duration.ofMinutes(10),
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private static Map<String, String> query(String url) {
        return Arrays.stream(URI.create(url).getRawQuery().split("&"))
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(p -> p[0], p -> URLDecoder.decode(p[1], StandardCharsets.UTF_8)));
    }

    @Test
    void firma_un_enlace_absoluto_al_backend_que_caduca_con_el_ttl() {
        var url = signerAt(NOW, SECRET).signedReadUrl("fotos/u1/a b.jpg");

        assertThat(url.value()).startsWith("https://api.example.com/api/files?key=fotos%2Fu1%2Fa+b.jpg&expires=");
        assertThat(url.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
    }

    @Test
    void acepta_su_propio_enlace_mientras_no_caduca() {
        var signer = signerAt(NOW, SECRET);
        var q = query(signer.signedReadUrl("fotos/a.jpg").value());

        assertThat(signer.verifies(q.get("key"), Long.parseLong(q.get("expires")), q.get("signature"))).isTrue();
    }

    @Test
    void rechaza_el_enlace_caducado_otra_clave_o_una_caducidad_alargada() {
        var q = query(signerAt(NOW, SECRET).signedReadUrl("fotos/a.jpg").value());
        long expires = Long.parseLong(q.get("expires"));

        assertThat(signerAt(NOW.plus(Duration.ofMinutes(11)), SECRET).verifies("fotos/a.jpg", expires, q.get("signature")))
                .isFalse();
        assertThat(signerAt(NOW, SECRET).verifies("fotos/otra.jpg", expires, q.get("signature"))).isFalse();
        assertThat(signerAt(NOW, SECRET).verifies("fotos/a.jpg", expires + 3600, q.get("signature"))).isFalse();
    }

    @Test
    void rechaza_un_enlace_firmado_con_otro_secreto() {
        var q = query(signerAt(NOW, "b3RybyBzZWNyZXRvIGRlIDMyIGJ5dGVzIGFsIG1lbm9zIQ==").signedReadUrl("fotos/a.jpg").value());

        assertThat(signerAt(NOW, SECRET).verifies("fotos/a.jpg", Long.parseLong(q.get("expires")), q.get("signature")))
                .isFalse();
    }
}
