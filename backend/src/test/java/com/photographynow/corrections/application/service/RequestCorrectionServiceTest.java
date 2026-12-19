package com.photographynow.corrections.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.corrections.application.port.in.RequestCorrectionUseCase.Command;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.InvalidCorrectionException;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.PhotoNotAvailableException;
import com.photographynow.corrections.domain.Topic;
import com.photographynow.corrections.domain.QuotaExceededException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestCorrectionServiceTest {

    private final CorrectionsTestKit kit = new CorrectionsTestKit();

    @Test
    void creates_an_open_request_for_the_students_own_photo() {
        UUID photo = kit.photos.newPhotoOf(kit.ana);

        Correction c = kit.request.request(new Command(kit.ana, photo, Set.of(Topic.FRAMING, Topic.LIGHT),
                List.of(new Mark(62, 40), new Mark(20, 70)), "Más cielo, por favor"));

        assertThat(c.status()).isEqualTo(CorrectionStatus.REQUESTED);
        assertThat(c.studentId()).isEqualTo(kit.ana);
        assertThat(c.photoId()).isEqualTo(photo);
        assertThat(c.topics()).containsExactlyInAnyOrder(Topic.FRAMING, Topic.LIGHT);
        assertThat(c.marks()).hasSize(2);
        assertThat(c.requestedAt()).isEqualTo(CorrectionsTestKit.START);
        assertThat(kit.corrections.stored(c.id())).isNotNull();
    }

    @Test
    void the_free_plan_quota_blocks_the_request_after_the_limit_and_stores_nothing_more() {
        kit.quota.limit = Optional.of(1);
        kit.requestBy(kit.ana);

        assertThatThrownBy(() -> kit.requestBy(kit.ana)).isInstanceOf(QuotaExceededException.class)
                .satisfies(e -> assertThat(((QuotaExceededException) e).quota()).isEqualTo(1));
        assertThat(kit.corrections.byId).hasSize(1);
        assertThat(kit.rewards.requested).containsExactly(kit.ana);   // la rechazada no da premio
    }

    @Test
    void the_quota_is_per_person_and_unlimited_when_the_plan_has_none() {
        kit.quota.limit = Optional.of(1);
        kit.requestBy(kit.ana);
        assertThat(kit.requestBy(kit.luis).studentId()).isEqualTo(kit.luis);   // otra persona, su propio cupo

        kit.quota.limit = Optional.empty();   // Premium
        for (int i = 0; i < 5; i++) {
            kit.requestBy(kit.ana);
        }
        assertThat(kit.corrections.byId).hasSize(7);
    }

    @Test
    void a_cancelled_request_gives_the_slot_back() {
        kit.quota.limit = Optional.of(1);
        Correction first = kit.requestBy(kit.ana);
        kit.cancel.cancel(kit.ana, first.id());

        assertThat(kit.requestBy(kit.ana).status()).isEqualTo(CorrectionStatus.REQUESTED);
    }

    @Test
    void the_quota_resets_at_midnight_spanish_time() {
        kit.quota.limit = Optional.of(1);
        kit.requestBy(kit.ana);                       // 15 de diciembre, 11:00 en España
        kit.clock.advance(Duration.ofHours(12));      // 23:00 en España: el mismo día
        assertThatThrownBy(() -> kit.requestBy(kit.ana)).isInstanceOf(QuotaExceededException.class);
        kit.clock.advance(Duration.ofHours(1));       // medianoche en España: día nuevo

        assertThat(kit.requestBy(kit.ana)).isNotNull();
    }

    @Test
    void rejects_someone_elses_photo_and_does_not_say_whether_it_exists() {
        UUID lusPhoto = kit.photos.newPhotoOf(kit.luis);

        assertThatThrownBy(() -> kit.request.request(new Command(kit.ana, lusPhoto, Set.of(), List.of(), null)))
                .isInstanceOf(PhotoNotAvailableException.class);
        assertThatThrownBy(() -> kit.request.request(new Command(kit.ana, UUID.randomUUID(), Set.of(), List.of(), null)))
                .isInstanceOf(PhotoNotAvailableException.class)
                .hasMessage(new PhotoNotAvailableException().getMessage());
    }

    @Test
    void rejects_a_deleted_photo() {
        UUID photo = kit.photos.newPhotoOf(kit.ana);
        kit.photos.delete(photo);

        assertThatThrownBy(() -> kit.request.request(new Command(kit.ana, photo, Set.of(), List.of(), null)))
                .isInstanceOf(PhotoNotAvailableException.class);
    }

    @Test
    void does_not_save_anything_when_the_request_breaks_a_rule() {
        UUID photo = kit.photos.newPhotoOf(kit.ana);
        List<Mark> four = List.of(new Mark(1, 1), new Mark(2, 2), new Mark(3, 3), new Mark(4, 4));

        assertThatThrownBy(() -> kit.request.request(new Command(kit.ana, photo, Set.of(), four, null)))
                .isInstanceOf(InvalidCorrectionException.class);

        assertThat(kit.listMine.list(kit.ana, com.photographynow.corrections.application.Paging.of(0, 10))).isEmpty();
    }
}
