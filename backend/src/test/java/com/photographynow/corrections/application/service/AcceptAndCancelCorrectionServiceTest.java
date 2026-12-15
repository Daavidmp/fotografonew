package com.photographynow.corrections.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AcceptAndCancelCorrectionServiceTest {

    private final CorrectionsTestKit kit = new CorrectionsTestKit();
    private Correction request;

    @BeforeEach
    void anaHasAskedForACorrection() {
        request = kit.anaRequests();
    }

    // ------------------------------------------------------------------ aceptar

    @Test
    void a_corrector_takes_an_open_request() {
        Correction taken = kit.accept.accept(kit.angel, request.id());

        assertThat(taken.status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
        assertThat(taken.correctorId()).isEqualTo(kit.angel.userId());
        assertThat(taken.acceptedAt()).isEqualTo(CorrectionsTestKit.START);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void taking_a_request_opens_the_chat_between_the_student_and_the_corrector() {
        kit.accept.accept(kit.angel, request.id());

        assertThat(kit.chat.opened).singleElement().satisfies(opened -> {
            assertThat(opened.correctionId()).isEqualTo(request.id().value());
            assertThat(opened.studentId()).isEqualTo(kit.ana);
            assertThat(opened.correctorId()).isEqualTo(kit.angel.userId());
        });
    }

    @Test
    void no_chat_is_opened_when_the_request_cannot_be_taken() {
        kit.accept.accept(kit.angel, request.id());
        kit.chat.opened.clear();

        assertThatThrownBy(() -> kit.accept.accept(kit.marta, request.id())).isInstanceOf(CorrectionNotOpenException.class);
        assertThatThrownBy(() -> kit.accept.accept(new Actor(kit.luis, false, false), request.id()))
                .isInstanceOf(NotAllowedToCorrectException.class);

        assertThat(kit.chat.opened).isEmpty();
    }

    @Test
    void if_the_chat_cannot_be_opened_the_acceptance_fails_too() {
        kit.chat.failing = true;

        assertThatThrownBy(() -> kit.accept.accept(kit.angel, request.id())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void admins_can_take_requests_too() {
        assertThat(kit.accept.accept(kit.admin, request.id()).correctorId()).isEqualTo(kit.admin.userId());
    }

    @Test
    void a_student_cannot_take_requests() {
        Actor student = new Actor(kit.luis, false, false);

        assertThatThrownBy(() -> kit.accept.accept(student, request.id())).isInstanceOf(NotAllowedToCorrectException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.REQUESTED);
    }

    @Test
    void nobody_can_take_their_own_request_not_even_an_admin() {
        Actor anaWhoIsAlsoAdmin = new Actor(kit.ana, true, true);

        assertThatThrownBy(() -> kit.accept.accept(anaWhoIsAlsoAdmin, request.id()))
                .isInstanceOf(NotAllowedToCorrectException.class)
                .hasMessageContaining("tu propia foto");
    }

    @Test
    void a_request_already_taken_is_no_longer_available() {
        kit.accept.accept(kit.angel, request.id());

        assertThatThrownBy(() -> kit.accept.accept(kit.marta, request.id())).isInstanceOf(CorrectionNotOpenException.class);
        assertThat(kit.corrections.stored(request.id()).correctorId()).isEqualTo(kit.angel.userId());   // sigue siendo de Ángel
    }

    @Test
    void when_two_correctors_race_the_loser_is_told_it_is_gone_and_the_winner_keeps_it() {
        // Marta se adelanta justo entre la comprobación de Ángel y su asignación.
        kit.corrections.beforeAssign = () -> kit.corrections.assignIfRequested(request.id(), kit.marta.userId(), CorrectionsTestKit.START);

        assertThatThrownBy(() -> kit.accept.accept(kit.angel, request.id())).isInstanceOf(CorrectionNotOpenException.class);

        assertThat(kit.corrections.stored(request.id()).correctorId()).isEqualTo(kit.marta.userId());
    }

    @Test
    void a_cancelled_request_cannot_be_taken() {
        kit.cancel.cancel(kit.ana, request.id());

        assertThatThrownBy(() -> kit.accept.accept(kit.angel, request.id())).isInstanceOf(CorrectionNotOpenException.class);
    }

    @Test
    void an_unknown_request_is_not_found() {
        assertThatThrownBy(() -> kit.accept.accept(kit.angel, CorrectionId.generate())).isInstanceOf(CorrectionNotFoundException.class);
    }

    // ------------------------------------------------------------------ cancelar

    @Test
    void the_student_cancels_her_open_request() {
        kit.cancel.cancel(kit.ana, request.id());

        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.CANCELLED);
    }

    @Test
    void she_cannot_cancel_after_a_corrector_took_it() {
        kit.accept.accept(kit.angel, request.id());

        assertThatThrownBy(() -> kit.cancel.cancel(kit.ana, request.id())).isInstanceOf(CorrectionNotOpenException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void somebody_else_cannot_cancel_it_and_just_sees_not_found() {
        assertThatThrownBy(() -> kit.cancel.cancel(kit.luis, request.id())).isInstanceOf(CorrectionNotFoundException.class);
        assertThatThrownBy(() -> kit.cancel.cancel(UUID.randomUUID(), CorrectionId.generate())).isInstanceOf(CorrectionNotFoundException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.REQUESTED);
    }

    @Test
    void if_a_corrector_takes_it_while_she_is_cancelling_the_corrector_wins() {
        kit.corrections.beforeCancel = () -> kit.corrections.assignIfRequested(request.id(), kit.angel.userId(), CorrectionsTestKit.START);

        assertThatThrownBy(() -> kit.cancel.cancel(kit.ana, request.id())).isInstanceOf(CorrectionNotOpenException.class);

        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void cancelling_twice_reports_that_it_is_not_available() {
        kit.cancel.cancel(kit.ana, request.id());

        assertThatThrownBy(() -> kit.cancel.cancel(kit.ana, request.id())).isInstanceOf(CorrectionNotOpenException.class);
    }
}
