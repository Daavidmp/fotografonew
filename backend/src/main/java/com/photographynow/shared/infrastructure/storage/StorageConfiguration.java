package com.photographynow.shared.infrastructure.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.net.URI;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** Crea los clientes de S3 a partir de la configuración. Spring cierra ambos al apagar la aplicación. */
@Configuration
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3", matchIfMissing = true)
@EnableConfigurationProperties(S3Properties.class)
class StorageConfiguration {

    @Bean
    S3Client s3Client(S3Properties p) {
        var builder = S3Client.builder()
                .region(Region.of(p.region()))
                .credentialsProvider(credentials(p))
                .serviceConfiguration(s3Configuration(p))
                // Desde 2025 el SDK añade sumas de verificación por defecto que R2, B2 y MinIO antiguos no siempre aceptan.
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        if (p.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(p.endpoint()));
        }
        return builder.build();
    }

    @Bean
    S3Presigner s3Presigner(S3Properties p) {
        var builder = S3Presigner.builder()
                .region(Region.of(p.region()))
                .credentialsProvider(credentials(p))
                .serviceConfiguration(s3Configuration(p));
        if (p.hasCustomEndpoint()) {
            builder.endpointOverride(URI.create(p.endpoint()));
        }
        return builder.build();
    }

    private static StaticCredentialsProvider credentials(S3Properties p) {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(p.accessKey(), p.secretKey()));
    }

    private static S3Configuration s3Configuration(S3Properties p) {
        return S3Configuration.builder().pathStyleAccessEnabled(p.pathStyle()).build();
    }
}
