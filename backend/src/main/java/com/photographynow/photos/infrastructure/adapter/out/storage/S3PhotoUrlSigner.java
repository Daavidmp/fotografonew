package com.photographynow.photos.infrastructure.adapter.out.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.photographynow.photos.application.SignedUrl;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import com.photographynow.shared.infrastructure.storage.S3Properties;
import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/** Firma enlaces de lectura temporales. La firma se calcula en local, sin llamar al almacén. */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3", matchIfMissing = true)
class S3PhotoUrlSigner implements PhotoUrlSigner {

    private final S3Presigner presigner;
    private final String bucket;
    private final Duration ttl;
    private final Clock clock;

    S3PhotoUrlSigner(S3Presigner presigner, S3Properties properties, Clock clock) {
        this.presigner = presigner;
        this.bucket = properties.bucket();
        this.ttl = properties.urlTtl();
        this.clock = clock;
    }

    @Override
    public SignedUrl signedReadUrl(String key) {
        var request = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(GetObjectRequest.builder().bucket(bucket).key(key).build())
                .build();
        return new SignedUrl(presigner.presignGetObject(request).url().toString(), clock.instant().plus(ttl));
    }

    /** Los enlaces de S3 los comprueba el propio almacén; esta aplicación no sirve ninguno. */
    @Override
    public boolean verifies(String key, long expiresAtEpochSecond, String signature) {
        return false;
    }
}
