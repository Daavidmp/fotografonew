package com.photographynow.photos.application.service;

import static com.photographynow.photos.application.service.PhotosTestKit.BAD_FILE;
import static com.photographynow.photos.application.service.PhotosTestKit.GOOD_JPEG;
import static com.photographynow.photos.application.service.PhotosTestKit.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.photos.application.port.in.UploadPhotoUseCase.Command;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoTooLargeException;
import com.photographynow.photos.domain.UnsupportedImageException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UploadPhotoServiceTest {

    private final PhotosTestKit kit = new PhotosTestKit();
    private final UUID ana = UUID.randomUUID();

    @Test
    void stores_the_file_and_the_photo_record() {
        Photo photo = kit.upload.upload(new Command(ana, GOOD_JPEG));

        assertThat(photo.ownerId()).isEqualTo(ana);
        assertThat(photo.width()).isEqualTo(4000);
        assertThat(photo.sizeBytes()).isEqualTo(GOOD_JPEG.length);
        assertThat(photo.createdAt()).isEqualTo(NOW);
        assertThat(kit.photos.findById(photo.id())).contains(photo);
        assertThat(kit.files.stored.get(photo.storageKey())).isEqualTo(GOOD_JPEG);
        assertThat(kit.files.contentTypes.get(photo.storageKey())).isEqualTo("image/jpeg");
    }

    @Test
    void the_content_type_comes_from_the_inspection_never_from_the_client() {
        Photo photo = kit.upload.upload(new Command(ana, GOOD_JPEG));

        assertThat(kit.inspector.inspections).isEqualTo(1);
        assertThat(kit.files.contentTypes.get(photo.storageKey())).isEqualTo(photo.format().contentType());
    }

    @Test
    void rejects_a_file_that_is_not_an_image_without_storing_anything() {
        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, BAD_FILE))).isInstanceOf(UnsupportedImageException.class);

        assertThat(kit.files.stored).isEmpty();
        assertThat(kit.photos.size()).isZero();
    }

    @Test
    void rejects_an_oversized_file_before_spending_time_decoding_it() {
        byte[] huge = new byte[(int) Photo.MAX_SIZE_BYTES + 1];

        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, huge))).isInstanceOf(PhotoTooLargeException.class);

        assertThat(kit.inspector.inspections).isZero();
        assertThat(kit.files.stored).isEmpty();
    }

    @Test
    void rejects_an_empty_or_missing_file() {
        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, new byte[0]))).isInstanceOf(UnsupportedImageException.class);
        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, null))).isInstanceOf(UnsupportedImageException.class);
    }

    @Test
    void if_saving_the_record_fails_the_file_is_removed_so_no_garbage_is_left() {
        kit.photos.failOnSave = true;

        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, GOOD_JPEG)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("base de datos");

        assertThat(kit.files.stored).isEmpty();
    }

    @Test
    void the_original_error_is_reported_even_if_cleaning_up_also_fails() {
        kit.photos.failOnSave = true;
        kit.files.failOnDelete = true;

        assertThatThrownBy(() -> kit.upload.upload(new Command(ana, GOOD_JPEG)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("base de datos");
    }
}
