package com.photographynow.photos.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PhotoTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();
    private static final ImageInfo JPEG_4000x3000 = new ImageInfo(ImageFormat.JPEG, 4000, 3000);

    @Test
    void a_new_photo_records_who_owns_it_and_its_dimensions() {
        Photo photo = Photo.upload(OWNER, JPEG_4000x3000, 3_500_000, NOW);

        assertThat(photo.ownerId()).isEqualTo(OWNER);
        assertThat(photo.format()).isEqualTo(ImageFormat.JPEG);
        assertThat(photo.width()).isEqualTo(4000);
        assertThat(photo.height()).isEqualTo(3000);
        assertThat(photo.sizeBytes()).isEqualTo(3_500_000);
        assertThat(photo.createdAt()).isEqualTo(NOW);
        assertThat(photo.isDeleted()).isFalse();
    }

    @Test
    void the_storage_key_groups_files_by_owner_and_never_uses_the_original_file_name() {
        Photo photo = Photo.upload(OWNER, JPEG_4000x3000, 1000, NOW);

        assertThat(photo.storageKey()).isEqualTo("photos/" + OWNER + "/" + photo.id() + ".jpg");
        assertThat(Photo.upload(OWNER, new ImageInfo(ImageFormat.PNG, 10, 10), 1000, NOW).storageKey()).endsWith(".png");
    }

    @Test
    void two_uploads_never_share_a_key() {
        assertThat(Photo.upload(OWNER, JPEG_4000x3000, 1000, NOW).storageKey())
                .isNotEqualTo(Photo.upload(OWNER, JPEG_4000x3000, 1000, NOW).storageKey());
    }

    @Test
    void accepts_up_to_25_megabytes_and_rejects_more() {
        assertThatCode(() -> Photo.upload(OWNER, JPEG_4000x3000, Photo.MAX_SIZE_BYTES, NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Photo.upload(OWNER, JPEG_4000x3000, Photo.MAX_SIZE_BYTES + 1, NOW))
                .isInstanceOf(PhotoTooLargeException.class);
    }

    @Test
    void rejects_an_empty_file() {
        assertThatThrownBy(() -> Photo.upload(OWNER, JPEG_4000x3000, 0, NOW)).isInstanceOf(UnsupportedImageException.class);
        assertThatThrownBy(() -> Photo.requireAcceptableSize(0)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void knows_who_owns_it() {
        Photo photo = Photo.upload(OWNER, JPEG_4000x3000, 1000, NOW);

        assertThat(photo.isOwnedBy(OWNER)).isTrue();
        assertThat(photo.isOwnedBy(UUID.randomUUID())).isFalse();
    }

    @Test
    void deleting_marks_the_moment_and_a_second_delete_does_not_change_it() {
        Photo photo = Photo.upload(OWNER, JPEG_4000x3000, 1000, NOW);

        photo.delete(NOW.plusSeconds(60));
        photo.delete(NOW.plusSeconds(120));

        assertThat(photo.isDeleted()).isTrue();
        assertThat(photo.deletedAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void image_info_rejects_invalid_dimensions() {
        assertThatThrownBy(() -> new ImageInfo(ImageFormat.JPEG, 0, 100)).isInstanceOf(UnsupportedImageException.class);
        assertThatThrownBy(() -> new ImageInfo(ImageFormat.JPEG, 100, -1)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void image_info_rejects_more_than_100_megapixels() {
        assertThatCode(() -> new ImageInfo(ImageFormat.JPEG, 10_000, 10_000)).doesNotThrowAnyException();   // exactamente 100 MP
        assertThatThrownBy(() -> new ImageInfo(ImageFormat.JPEG, 10_001, 10_000)).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void only_jpeg_and_png_are_known_formats() {
        assertThat(ImageFormat.fromContentType("image/jpeg")).contains(ImageFormat.JPEG);
        assertThat(ImageFormat.fromContentType("image/png")).contains(ImageFormat.PNG);
        assertThat(ImageFormat.fromContentType("image/gif")).isEmpty();
        assertThat(ImageFormat.fromContentType("image/heic")).isEmpty();
    }
}
