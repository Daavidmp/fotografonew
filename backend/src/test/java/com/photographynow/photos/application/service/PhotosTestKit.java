package com.photographynow.photos.application.service;

import com.photographynow.photos.application.SignedUrl;
import com.photographynow.photos.application.port.out.ImageInspector;
import com.photographynow.photos.application.port.out.LoadPhotoPort;
import com.photographynow.photos.application.PhotoFile;
import com.photographynow.photos.application.port.out.PhotoFileStore;
import com.photographynow.photos.application.port.out.PhotoUrlSigner;
import com.photographynow.photos.application.port.out.SavePhotoPort;
import com.photographynow.photos.domain.ImageFormat;
import com.photographynow.photos.domain.ImageInfo;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import com.photographynow.photos.domain.UnsupportedImageException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Piezas en memoria compartidas por los tests de los casos de uso de fotos. */
class PhotosTestKit {

    static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    static final byte[] GOOD_JPEG = "JPEG-valido".getBytes();
    static final byte[] BAD_FILE = "no-es-una-imagen".getBytes();

    final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    final InMemoryPhotos photos = new InMemoryPhotos();
    final InMemoryFileStore files = new InMemoryFileStore();
    final CountingInspector inspector = new CountingInspector();

    final UploadPhotoService upload = new UploadPhotoService(inspector, files, photos, clock);
    final GetPhotoService get = new GetPhotoService(photos, new FakeSigner());
    final DeletePhotoService delete = new DeletePhotoService(photos, photos, files, clock);

    static class InMemoryPhotos implements LoadPhotoPort, SavePhotoPort {
        private final Map<PhotoId, Photo> byId = new HashMap<>();
        boolean failOnSave = false;

        @Override
        public Optional<Photo> findById(PhotoId id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Photo save(Photo photo) {
            if (failOnSave) {
                throw new IllegalStateException("la base de datos no responde");
            }
            byId.put(photo.id(), photo);
            return photo;
        }

        int size() {
            return byId.size();
        }
    }

    static class InMemoryFileStore implements PhotoFileStore {
        final Map<String, byte[]> stored = new HashMap<>();
        final Map<String, String> contentTypes = new HashMap<>();
        boolean failOnDelete = false;

        @Override
        public void put(String key, byte[] content, String contentType) {
            stored.put(key, content);
            contentTypes.put(key, contentType);
        }

        @Override
        public Optional<PhotoFile> read(String key) {
            return Optional.ofNullable(stored.get(key)).map(bytes -> new PhotoFile(bytes, contentTypes.get(key)));
        }

        @Override
        public void delete(String key) {
            if (failOnDelete) {
                throw new IllegalStateException("el almacén no responde");
            }
            stored.remove(key);
        }
    }

    /** Acepta "JPEG-valido" como una foto de 4000x3000 y rechaza todo lo demás; cuenta las inspecciones. */
    static class CountingInspector implements ImageInspector {
        int inspections = 0;

        @Override
        public ImageInfo inspect(byte[] content) {
            inspections++;
            if (!new String(content).startsWith("JPEG")) {
                throw new UnsupportedImageException("Solo se admiten fotos JPEG o PNG");
            }
            return new ImageInfo(ImageFormat.JPEG, 4000, 3000);
        }
    }

    static class FakeSigner implements PhotoUrlSigner {
        @Override
        public SignedUrl signedReadUrl(String key) {
            return new SignedUrl("https://archivos.test/" + key + "?firma=abc", NOW.plusSeconds(600));
        }

        /** Solo vale la firma "abc" y mientras no haya pasado la caducidad respecto a NOW. */
        @Override
        public boolean verifies(String key, long expiresAtEpochSecond, String signature) {
            return "abc".equals(signature) && expiresAtEpochSecond >= NOW.getEpochSecond();
        }
    }
}
