package com.photographynow.photos.infrastructure.adapter.out.storage;

import com.photographynow.photos.application.port.out.PhotoFileStore;
import com.photographynow.shared.infrastructure.storage.S3Properties;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Guarda y borra archivos en un almacén compatible con S3. El bucket es privado. */
@Component
class S3PhotoFileStore implements PhotoFileStore {

    private final S3Client s3;
    private final String bucket;

    S3PhotoFileStore(S3Client s3, S3Properties properties) {
        this.s3 = s3;
        this.bucket = properties.bucket();
    }

    @Override
    public void put(String key, byte[] content, String contentType) {
        s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
                RequestBody.fromBytes(content));
    }

    @Override
    public void delete(String key) {
        // S3 responde correctamente aunque la clave no exista, así que ya es idempotente.
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }
}
