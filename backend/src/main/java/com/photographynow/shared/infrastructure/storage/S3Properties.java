package com.photographynow.shared.infrastructure.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Conexión con un almacén de objetos compatible con S3. Cambiar de proveedor es solo cambiar estos valores:
 * <ul>
 *   <li>MinIO (desarrollo): {@code endpoint=http://localhost:9000}</li>
 *   <li>Cloudflare R2: {@code endpoint=https://<cuenta>.r2.cloudflarestorage.com}, {@code region=auto}</li>
 *   <li>Backblaze B2: {@code endpoint=https://s3.<región>.backblazeb2.com}</li>
 *   <li>AWS S3: sin {@code endpoint} y con la región real (por ejemplo {@code eu-central-1})</li>
 * </ul>
 *
 * @param endpoint  vacío para usar AWS
 * @param pathStyle {@code true} para MinIO y la mayoría de servicios compatibles
 * @param urlTtl    cuánto duran los enlaces temporales a las fotos
 */
@Validated
@ConfigurationProperties(prefix = "app.storage.s3")
public record S3Properties(
        String endpoint,
        @NotBlank String region,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        boolean pathStyle,
        @NotNull Duration urlTtl) {

    public boolean hasCustomEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }
}
