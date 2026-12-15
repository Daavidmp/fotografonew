package com.photographynow.photos.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de la tabla {@code photos}. La columna {@code exif} (jsonb) todavía no se usa. */
@Entity
@Table(name = "photos")
class PhotoJpaEntity {

    @Id
    UUID id;

    @Column(name = "owner_id", nullable = false)
    UUID ownerId;

    @Column(name = "storage_key", nullable = false)
    String storageKey;

    @Column(name = "content_type", nullable = false)
    String contentType;

    @Column(name = "size_bytes", nullable = false)
    long sizeBytes;

    Integer width;

    Integer height;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "deleted_at")
    Instant deletedAt;

    protected PhotoJpaEntity() {
        // lo exige JPA
    }
}
