package com.photographynow.photos.application.service;

import static com.photographynow.photos.application.service.PhotosTestKit.GOOD_JPEG;
import static org.assertj.core.api.Assertions.assertThat;

import com.photographynow.photos.application.PhotoSummary;
import com.photographynow.photos.application.port.in.UploadPhotoUseCase.Command;
import com.photographynow.photos.domain.Photo;
import com.photographynow.photos.domain.PhotoId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PhotoLookupServiceTest {

    private final PhotosTestKit kit = new PhotosTestKit();
    private final PhotoLookupService service = new PhotoLookupService(kit.photos, new PhotosTestKit.FakeSigner());
    private final UUID ana = UUID.randomUUID();
    private Photo photo;

    @BeforeEach
    void anaHasUploadedAPhoto() {
        photo = kit.upload.upload(new Command(ana, GOOD_JPEG));
    }

    @Test
    void gives_the_summary_other_contexts_need() {
        assertThat(service.findActive(photo.id())).contains(new PhotoSummary(photo.id(), ana, 4000, 3000));
    }

    @Test
    void does_not_find_a_deleted_photo_and_reports_it_as_empty_not_as_an_error() {
        kit.delete.delete(ana, photo.id());

        assertThat(service.findActive(photo.id())).isEmpty();
        assertThat(service.findSignedUrl(photo.id())).isEmpty();
    }

    @Test
    void does_not_find_an_unknown_photo() {
        assertThat(service.findActive(PhotoId.generate())).isEmpty();
        assertThat(service.findSignedUrl(PhotoId.generate())).isEmpty();
    }

    @Test
    void signs_a_temporary_link_for_an_existing_photo() {
        assertThat(service.findSignedUrl(photo.id())).hasValueSatisfying(url -> assertThat(url.value()).contains(photo.storageKey()));
    }
}
