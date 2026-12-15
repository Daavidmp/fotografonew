package com.photographynow.photos.application.service;

import static com.photographynow.photos.application.service.PhotosTestKit.GOOD_JPEG;
import static com.photographynow.photos.application.service.PhotosTestKit.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.photos.application.port.in.UploadPhotoUseCase.Command;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeletePhotoServiceTest {

    private final PhotosTestKit kit = new PhotosTestKit();
    private final UUID ana = UUID.randomUUID();
    private final UUID luis = UUID.randomUUID();
    private Photo anasPhoto;

    @BeforeEach
    void anaHasUploadedAPhoto() {
        anasPhoto = kit.upload.upload(new Command(ana, GOOD_JPEG));
    }

    @Test
    void the_owner_deletes_the_record_and_the_file() {
        kit.delete.delete(ana, anasPhoto.id());

        assertThat(kit.photos.findById(anasPhoto.id()).orElseThrow().deletedAt()).isEqualTo(NOW);
        assertThat(kit.files.stored).doesNotContainKey(anasPhoto.storageKey());
    }

    @Test
    void someone_else_cannot_delete_it_and_the_file_stays() {
        assertThatThrownBy(() -> kit.delete.delete(luis, anasPhoto.id())).isInstanceOf(PhotoNotFoundException.class);

        assertThat(kit.photos.findById(anasPhoto.id()).orElseThrow().isDeleted()).isFalse();
        assertThat(kit.files.stored).containsKey(anasPhoto.storageKey());
    }

    @Test
    void deleting_twice_reports_not_found_the_second_time() {
        kit.delete.delete(ana, anasPhoto.id());

        assertThatThrownBy(() -> kit.delete.delete(ana, anasPhoto.id())).isInstanceOf(PhotoNotFoundException.class);
    }

    @Test
    void if_the_storage_is_down_the_photo_is_still_deleted_for_the_user() {
        kit.files.failOnDelete = true;

        kit.delete.delete(ana, anasPhoto.id());

        assertThat(kit.photos.findById(anasPhoto.id()).orElseThrow().isDeleted()).isTrue();
    }
}
