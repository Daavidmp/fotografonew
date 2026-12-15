package com.photographynow.photos.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Foto subida por una persona. El archivo en sí vive en el almacén de objetos;
 * aquí solo se conoce dónde ({@code storageKey}) y sus datos.
 * <p>
 * El propietario se referencia por su identificador ({@code UUID}) y no por un tipo del contexto
 * {@code identity}, para que los dos contextos no dependan el uno del otro.
 */
public final class Photo {

    public static final long MAX_SIZE_BYTES = 25L * 1024 * 1024;   // 25 MB, lo que anuncia la pantalla de subida

    private final PhotoId id;
    private final UUID ownerId;
    private final String storageKey;
    private final ImageFormat format;
    private final long sizeBytes;
    private final int width;
    private final int height;
    private final Instant createdAt;
    private Instant deletedAt;

    private Photo(PhotoId id, UUID ownerId, String storageKey, ImageFormat format, long sizeBytes,
                  int width, int height, Instant createdAt, Instant deletedAt) {
        this.id = Objects.requireNonNull(id);
        this.ownerId = Objects.requireNonNull(ownerId);
        this.storageKey = Objects.requireNonNull(storageKey);
        this.format = Objects.requireNonNull(format);
        this.sizeBytes = sizeBytes;
        this.width = width;
        this.height = height;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.deletedAt = deletedAt;
    }

    /** Se puede llamar antes de inspeccionar el archivo, para no gastar tiempo en uno que ya sabemos que no vale. */
    public static void requireAcceptableSize(long sizeBytes) {
        if (sizeBytes <= 0) {
            throw new UnsupportedImageException("El archivo está vacío");
        }
        if (sizeBytes > MAX_SIZE_BYTES) {
            throw new PhotoTooLargeException(MAX_SIZE_BYTES);
        }
    }

    public static Photo upload(UUID ownerId, ImageInfo image, long sizeBytes, Instant now) {
        requireAcceptableSize(sizeBytes);
        PhotoId id = PhotoId.generate();
        // La clave nunca incluye el nombre original del archivo: podría traer caracteres raros o datos personales.
        String key = "photos/" + ownerId + "/" + id + "." + image.format().extension();
        return new Photo(id, ownerId, key, image.format(), sizeBytes, image.width(), image.height(), now, null);
    }

    public static Photo restore(PhotoId id, UUID ownerId, String storageKey, ImageFormat format, long sizeBytes,
                                int width, int height, Instant createdAt, Instant deletedAt) {
        return new Photo(id, ownerId, storageKey, format, sizeBytes, width, height, createdAt, deletedAt);
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerId.equals(userId);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void delete(Instant at) {
        if (deletedAt == null) {
            deletedAt = Objects.requireNonNull(at);
        }
    }

    public PhotoId id() { return id; }
    public UUID ownerId() { return ownerId; }
    public String storageKey() { return storageKey; }
    public ImageFormat format() { return format; }
    public long sizeBytes() { return sizeBytes; }
    public int width() { return width; }
    public int height() { return height; }
    public Instant createdAt() { return createdAt; }
    public Instant deletedAt() { return deletedAt; }
}
