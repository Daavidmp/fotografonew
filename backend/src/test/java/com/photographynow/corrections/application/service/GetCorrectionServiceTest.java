package com.photographynow.corrections.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.CorrectionView;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GetCorrectionServiceTest {

    private final CorrectionsTestKit kit = new CorrectionsTestKit();
    private Correction request;

    @BeforeEach
    void anaHasAskedForACorrection() {
        request = kit.anaRequests();
    }

    private Actor student(UUID id) {
        return new Actor(id, false, false);
    }

    @Test
    void the_student_sees_her_request_with_a_link_to_her_photo() {
        CorrectionView view = kit.get.get(student(kit.ana), request.id());

        assertThat(view.correction().id()).isEqualTo(request.id());
        assertThat(view.photo()).isPresent();
        assertThat(view.photo().orElseThrow().url()).contains(request.photoId().toString());
    }

    @Test
    void any_corrector_can_look_at_an_open_request_before_deciding_to_take_it() {
        assertThat(kit.get.get(kit.angel, request.id()).correction().id()).isEqualTo(request.id());
        assertThat(kit.get.get(kit.marta, request.id()).correction().id()).isEqualTo(request.id());
    }

    @Test
    void once_taken_only_the_assigned_corrector_the_student_and_admins_can_see_it() {
        kit.accept.accept(kit.angel, request.id());

        assertThat(kit.get.get(kit.angel, request.id())).isNotNull();
        assertThat(kit.get.get(student(kit.ana), request.id())).isNotNull();
        assertThat(kit.get.get(kit.admin, request.id())).isNotNull();
        assertThatThrownBy(() -> kit.get.get(kit.marta, request.id())).isInstanceOf(CorrectionNotFoundException.class);
    }

    @Test
    void another_student_cannot_see_it_and_gets_the_same_answer_as_for_one_that_does_not_exist() {
        assertThatThrownBy(() -> kit.get.get(student(kit.luis), request.id())).isInstanceOf(CorrectionNotFoundException.class);
        assertThatThrownBy(() -> kit.get.get(student(kit.luis), CorrectionId.generate())).isInstanceOf(CorrectionNotFoundException.class);
    }

    @Test
    void if_the_student_deleted_the_photo_the_correction_still_loads_without_a_link() {
        kit.photos.delete(request.photoId());

        CorrectionView view = kit.get.get(student(kit.ana), request.id());

        assertThat(view.photo()).isEmpty();
    }
}
