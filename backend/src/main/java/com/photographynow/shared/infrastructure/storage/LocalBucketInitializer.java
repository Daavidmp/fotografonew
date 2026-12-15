package com.photographynow.shared.infrastructure.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/**
 * Comodidad solo para desarrollo: crea el bucket si no existe. En producción el bucket se crea a mano,
 * privado y con los permisos justos, y esta clase ni se carga (solo vive en el perfil "local").
 * Si el almacén no está levantado no se aborta el arranque: se avisa y la aplicación sigue.
 */
@Component
@Profile("local")
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3", matchIfMissing = true)

class LocalBucketInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalBucketInitializer.class);

    private final S3Client s3;
    private final S3Properties properties;

    LocalBucketInitializer(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            s3.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
            log.info("Bucket '{}' creado en {}", properties.bucket(), properties.endpoint());
        } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException alreadyThere) {
            log.debug("El bucket '{}' ya existe", properties.bucket());
        } catch (RuntimeException e) {
            log.warn("No se pudo preparar el bucket '{}' en {} ({}). ¿Está levantado el almacén? Prueba: docker compose up -d s3",
                    properties.bucket(), properties.endpoint(), e.getMessage());
        }
    }
}
