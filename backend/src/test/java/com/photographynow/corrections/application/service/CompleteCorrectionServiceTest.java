package com.photographynow.corrections.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.port.in.CompleteCorrectionUseCase.Command;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.InvalidCorrectionException;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import com.photographynow.corrections.domain.Suggestion;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CompleteCorrectionServiceTest {

    private final CorrectionsTestKit kit = new CorrectionsTestKit();
    private Correction request;

    private final List<Suggestion> advice = List.of(
            new Suggestion("Mueve el encuadre a la derecha", "Así el pico queda en un tercio", new Mark(38, 46)),
            new Suggestion("Baja un punto la exposición", null, null));

    @BeforeEach
    void anaAskedAndAngelTookIt() {
        request = kit.anaRequests();
        kit.accept.accept(kit.angel, request.id());
    }

    @Test
    void the_corrector_completes_it_and_the_suggestions_are_stored() {
        kit.clock.advance(java.time.Duration.ofMinutes(10));

        Correction done = kit.complete.complete(kit.angel, request.id(), new Command(advice, new Crop(44, 12, 50, 64)));

        assertThat(done.status()).isEqualTo(CorrectionStatus.COMPLETED);
        Correction stored = kit.corrections.stored(request.id());
        assertThat(stored.status()).isEqualTo(CorrectionStatus.COMPLETED);
        assertThat(stored.suggestions()).isEqualTo(advice);
        assertThat(stored.crop()).isEqualTo(new Crop(44, 12, 50, 64));
        assertThat(stored.completedAt()).isEqualTo(CorrectionsTestKit.START.plusSeconds(600));
    }

    @Test
    void the_student_can_then_read_the_suggestions() {
        kit.complete.complete(kit.angel, request.id(), new Command(advice, null));

        Correction seen = kit.get.get(new Actor(kit.ana, false, false), request.id()).correction();

        assertThat(seen.suggestions()).hasSize(2);
        assertThat(seen.suggestions().getFirst().title()).isEqualTo("Mueve el encuadre a la derecha");
    }

    @Test
    void another_corrector_cannot_even_see_it_so_it_is_not_found() {
        assertThatThrownBy(() -> kit.complete.complete(kit.marta, request.id(), new Command(advice, null)))
                .isInstanceOf(CorrectionNotFoundException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void the_student_and_an_admin_who_does_not_hold_it_are_refused() {
        assertThatThrownBy(() -> kit.complete.complete(new Actor(kit.ana, false, false), request.id(), new Command(advice, null)))
                .isInstanceOf(NotAllowedToCorrectException.class);
        assertThatThrownBy(() -> kit.complete.complete(kit.admin, request.id(), new Command(advice, null)))
                .isInstanceOf(NotAllowedToCorrectException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void it_needs_at_least_one_suggestion_and_stores_nothing_otherwise() {
        assertThatThrownBy(() -> kit.complete.complete(kit.angel, request.id(), new Command(List.of(), null)))
                .isInstanceOf(InvalidCorrectionException.class);
        assertThat(kit.corrections.stored(request.id()).status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
        assertThat(kit.corrections.stored(request.id()).suggestions()).isEmpty();
    }

    @Test
    void delivering_twice_reports_that_it_is_already_completed_and_keeps_the_first_delivery() {
        kit.complete.complete(kit.angel, request.id(), new Command(advice, null));

        assertThatThrownBy(() -> kit.complete.complete(kit.angel, request.id(),
                new Command(List.of(new Suggestion("Otra cosa", null, null)), null)))
                .isInstanceOf(CorrectionNotOpenException.class).hasMessageContaining("ya está completada");
        assertThat(kit.corrections.stored(request.id()).suggestions()).isEqualTo(advice);
    }

    @Test
    void the_delivery_pays_xp_and_notifies_the_student_exactly_once_even_if_repeated() {
        kit.complete.complete(kit.angel, request.id(), new Command(advice, null));
        assertThatThrownBy(() -> kit.complete.complete(kit.angel, request.id(), new Command(advice, null)))
                .isInstanceOf(CorrectionNotOpenException.class);

        assertThat(kit.rewards.delivered).containsExactly(request.id().value());
        assertThat(kit.notifications.events).contains("completed:" + request.id().value());
        assertThat(kit.notifications.events.stream().filter(e -> e.startsWith("completed")).count()).isEqualTo(1);
    }

    @Test
    void a_refused_delivery_gives_no_reward_and_no_notification() {
        assertThatThrownBy(() -> kit.complete.complete(kit.marta, request.id(), new Command(advice, null)));

        assertThat(kit.rewards.delivered).isEmpty();
        assertThat(kit.notifications.events).noneMatch(e -> e.startsWith("completed"));
    }

    @Test
    void if_two_deliveries_race_exactly_one_is_kept() {
        List<Suggestion> first = List.of(new Suggestion("Entrega A", null, null));
        // Entre la comprobación y el guardado se cuela otra entrega (doble toque, reintento de red).
        kit.corrections.beforeComplete = () -> kit.corrections.completeIfInProgress(
                request.id(), kit.angel.userId(), first, null, CorrectionsTestKit.START);

        assertThatThrownBy(() -> kit.complete.complete(kit.angel, request.id(), new Command(advice, null)))
                .isInstanceOf(CorrectionNotOpenException.class);
        assertThat(kit.corrections.stored(request.id()).suggestions()).isEqualTo(first);
    }

    @Test
    void a_request_nobody_has_taken_cannot_be_completed() {
        Correction untaken = kit.anaRequests();

        assertThatThrownBy(() -> kit.complete.complete(kit.angel, untaken.id(), new Command(advice, null)))
                .isInstanceOf(CorrectionNotOpenException.class)
                .hasMessageContaining("en curso");
    }

    @Test
    void an_unknown_correction_is_not_found() {
        assertThatThrownBy(() -> kit.complete.complete(kit.angel, CorrectionId.generate(), new Command(advice, null)))
                .isInstanceOf(CorrectionNotFoundException.class);
    }
}
