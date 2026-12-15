package com.photographynow.photos.application.service;

import static com.photographynow.photos.application.service.PhotosTestKit.GOOD_JPEG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.photos.application.PhotoView;
import com.photographynow.photos.application.port.in.UploadPhotoUseCase.Command;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import com.photographynow.photos.domain.PhotoNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GetPhotoServiceTest {

    private final PhotosTestKit kit = new PhotosTestKit();
    private final UUID ana = UUID.randomUUID();
    private final UUID luis = UUID.randomUUID();
    private Photo anasPhoto;

    @BeforeEach
    void anaHasUploadedAPhoto() {
        anasPhoto = kit.upload.upload(new Command(ana, GOOD_JPEG));
    }

    @Test
    void the_owner_gets_the_photo_with_a_temporary_link() {
        PhotoView view = kit.get.get(ana, anasPhoto.id());

        assertThat(view.photo()).isEqualTo(anasPhoto);
        assertThat(view.url().value()).contains(anasPhoto.storageKey());
        assertThat(view.url().expiresAt()).isAfter(PhotosTestKit.NOW);
    }

    @Test
    void another_user_gets_not_found_not_forbidden_so_ids_cannot_be_probed() {
        assertThatThrownBy(() -> kit.get.get(luis, anasPhoto.id())).isInstanceOf(PhotoNotFoundException.class);
    }

    @Test
    void a_deleted_photo_is_not_found() {
        kit.delete.delete(ana, anasPhoto.id());

        assertThatThrownBy(() -> kit.get.get(ana, anasPhoto.id())).isInstanceOf(PhotoNotFoundException.class);
    }

    @Test
    void an_unknown_photo_is_not_found() {
        assertThatThrownBy(() -> kit.get.get(ana, PhotoId.generate())).isInstanceOf(PhotoNotFoundException.class);
    }
}
