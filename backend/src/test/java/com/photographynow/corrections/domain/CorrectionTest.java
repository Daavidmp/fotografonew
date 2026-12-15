package com.photographynow.corrections.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CorrectionTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private final UUID ana = UUID.randomUUID();
    private final UUID angel = UUID.randomUUID();
    private final UUID photo = UUID.randomUUID();

    private Correction newCorrection() {
        return Correction.request(ana, photo, Set.of(Topic.FRAMING, Topic.LIGHT), List.of(new Mark(62, 40)), "Quiero más cielo", NOW);
    }

    // ------------------------------------------------------------------ pedir

    @Test
    void a_new_request_starts_unassigned_with_what_the_student_asked() {
        Correction c = newCorrection();

        assertThat(c.status()).isEqualTo(CorrectionStatus.REQUESTED);
        assertThat(c.studentId()).isEqualTo(ana);
        assertThat(c.photoId()).isEqualTo(photo);
        assertThat(c.correctorId()).isNull();
        assertThat(c.topics()).containsExactlyInAnyOrder(Topic.FRAMING, Topic.LIGHT);
        assertThat(c.marks()).containsExactly(new Mark(62, 40));
        assertThat(c.note()).isEqualTo("Quiero más cielo");
        assertThat(c.requestedAt()).isEqualTo(NOW);
        assertThat(c.acceptedAt()).isNull();
    }

    @Test
    void topics_marks_and_note_are_optional() {
        Correction c = Correction.request(ana, photo, null, null, null, NOW);

        assertThat(c.topics()).isEmpty();
        assertThat(c.marks()).isEmpty();
        assertThat(c.note()).isNull();
    }

    @Test
    void allows_up_to_three_marks_and_rejects_a_fourth() {
        List<Mark> three = List.of(new Mark(1, 1), new Mark(2, 2), new Mark(3, 3));
        List<Mark> four = List.of(new Mark(1, 1), new Mark(2, 2), new Mark(3, 3), new Mark(4, 4));

        assertThatCode(() -> Correction.request(ana, photo, Set.of(), three, null, NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> Correction.request(ana, photo, Set.of(), four, null, NOW))
                .isInstanceOf(InvalidCorrectionException.class)
                .hasMessageContaining("3");
    }

    @Test
    void a_blank_note_is_treated_as_no_note_and_a_long_one_is_rejected() {
        assertThat(Correction.request(ana, photo, Set.of(), List.of(), "   ", NOW).note()).isNull();
        assertThat(Correction.request(ana, photo, Set.of(), List.of(), "  hola  ", NOW).note()).isEqualTo("hola");
        assertThatThrownBy(() -> Correction.request(ana, photo, Set.of(), List.of(), "x".repeat(501), NOW))
                .isInstanceOf(InvalidCorrectionException.class);
        assertThatCode(() -> Correction.request(ana, photo, Set.of(), List.of(), "x".repeat(500), NOW)).doesNotThrowAnyException();
    }

    @Test
    void marks_must_be_inside_the_photo() {
        assertThatCode(() -> new Mark(0, 100)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new Mark(-0.1, 50)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Mark(50, 100.1)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Mark(Double.NaN, 50)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Mark(50, Double.POSITIVE_INFINITY)).isInstanceOf(InvalidCorrectionException.class);
    }

    // ------------------------------------------------------------------ aceptar

    @Test
    void a_corrector_can_take_it() {
        Correction c = newCorrection();

        c.accept(angel, NOW.plusSeconds(30));

        assertThat(c.status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
        assertThat(c.correctorId()).isEqualTo(angel);
        assertThat(c.acceptedAt()).isEqualTo(NOW.plusSeconds(30));
    }

    @Test
    void nobody_can_correct_their_own_photo() {
        assertThatThrownBy(() -> newCorrection().accept(ana, NOW)).isInstanceOf(NotAllowedToCorrectException.class);
    }

    @Test
    void it_cannot_be_taken_twice() {
        Correction c = newCorrection();
        c.accept(angel, NOW);

        assertThatThrownBy(() -> c.accept(UUID.randomUUID(), NOW)).isInstanceOf(CorrectionNotOpenException.class);
    }

    @Test
    void a_cancelled_request_cannot_be_taken() {
        Correction c = newCorrection();
        c.cancel(ana);

        assertThatThrownBy(() -> c.accept(angel, NOW)).isInstanceOf(CorrectionNotOpenException.class);
    }

    // ------------------------------------------------------------------ cancelar

    @Test
    void the_student_can_cancel_while_nobody_has_taken_it() {
        Correction c = newCorrection();

        c.cancel(ana);

        assertThat(c.status()).isEqualTo(CorrectionStatus.CANCELLED);
    }

    @Test
    void it_cannot_be_cancelled_once_a_corrector_took_it() {
        Correction c = newCorrection();
        c.accept(angel, NOW);

        assertThatThrownBy(() -> c.cancel(ana)).isInstanceOf(CorrectionNotOpenException.class);
    }

    @Test
    void only_the_student_can_cancel_and_anyone_else_just_sees_it_as_not_found() {
        assertThatThrownBy(() -> newCorrection().cancel(angel)).isInstanceOf(CorrectionNotFoundException.class);
    }

    // ------------------------------------------------------------------ completar

    private static List<Suggestion> twoSuggestions() {
        return List.of(new Suggestion("Mueve el encuadre a la derecha", "Así el pico queda en un tercio", new Mark(38, 46)),
                new Suggestion("Baja un punto la exposición", null, null));
    }

    private Correction inProgress() {
        Correction c = newCorrection();
        c.accept(angel, NOW);
        return c;
    }

    @Test
    void the_assigned_corrector_completes_it_with_numbered_suggestions_and_a_crop() {
        Correction c = inProgress();
        Crop crop = new Crop(44, 12, 50, 64);

        c.complete(angel, twoSuggestions(), crop, NOW.plusSeconds(600));

        assertThat(c.status()).isEqualTo(CorrectionStatus.COMPLETED);
        assertThat(c.suggestions()).hasSize(2);
        assertThat(c.suggestions().getFirst().title()).isEqualTo("Mueve el encuadre a la derecha");
        assertThat(c.crop()).isEqualTo(crop);
        assertThat(c.completedAt()).isEqualTo(NOW.plusSeconds(600));
    }

    @Test
    void the_crop_is_optional() {
        Correction c = inProgress();

        c.complete(angel, twoSuggestions(), null, NOW);

        assertThat(c.crop()).isNull();
        assertThat(c.status()).isEqualTo(CorrectionStatus.COMPLETED);
    }

    @Test
    void at_least_one_suggestion_is_required_and_at_most_ten() {
        assertThatThrownBy(() -> inProgress().complete(angel, List.of(), null, NOW)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> inProgress().complete(angel, null, null, NOW)).isInstanceOf(InvalidCorrectionException.class);

        List<Suggestion> eleven = java.util.stream.IntStream.rangeClosed(1, 11).mapToObj(i -> new Suggestion("Consejo " + i, null, null)).toList();
        List<Suggestion> ten = eleven.subList(0, 10);
        assertThatThrownBy(() -> inProgress().complete(angel, eleven, null, NOW)).isInstanceOf(InvalidCorrectionException.class);
        assertThatCode(() -> inProgress().complete(angel, ten, null, NOW)).doesNotThrowAnyException();
    }

    @Test
    void only_the_corrector_who_has_it_can_complete_it() {
        Correction c = inProgress();

        assertThatThrownBy(() -> c.complete(UUID.randomUUID(), twoSuggestions(), null, NOW)).isInstanceOf(NotAllowedToCorrectException.class);
        assertThatThrownBy(() -> c.complete(ana, twoSuggestions(), null, NOW)).isInstanceOf(NotAllowedToCorrectException.class);
        assertThat(c.status()).isEqualTo(CorrectionStatus.IN_PROGRESS);
    }

    @Test
    void it_cannot_be_completed_unless_it_is_in_progress() {
        Correction open = newCorrection();
        Correction done = inProgress();
        done.complete(angel, twoSuggestions(), null, NOW);
        Correction cancelled = newCorrection();
        cancelled.cancel(ana);

        assertThatThrownBy(() -> open.complete(angel, twoSuggestions(), null, NOW)).isInstanceOf(CorrectionNotOpenException.class);
        assertThatThrownBy(() -> done.complete(angel, twoSuggestions(), null, NOW))
                .isInstanceOf(CorrectionNotOpenException.class).hasMessageContaining("ya está completada");
        assertThatThrownBy(() -> cancelled.complete(angel, twoSuggestions(), null, NOW)).isInstanceOf(CorrectionNotOpenException.class);
    }

    @Test
    void a_completed_correction_cannot_be_cancelled_or_taken_again() {
        Correction c = inProgress();
        c.complete(angel, twoSuggestions(), null, NOW);

        assertThatThrownBy(() -> c.cancel(ana)).isInstanceOf(CorrectionNotOpenException.class);
        assertThatThrownBy(() -> c.accept(UUID.randomUUID(), NOW)).isInstanceOf(CorrectionNotOpenException.class);
    }

    @Test
    void a_suggestion_needs_a_title_and_tidies_its_texts() {
        assertThatThrownBy(() -> new Suggestion("  ", "detalle", null)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Suggestion(null, null, null)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Suggestion("x".repeat(161), null, null)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Suggestion("ok", "x".repeat(1001), null)).isInstanceOf(InvalidCorrectionException.class);

        Suggestion s = new Suggestion("  Endereza el horizonte ", "   ", null);
        assertThat(s.title()).isEqualTo("Endereza el horizonte");
        assertThat(s.detail()).isNull();
    }

    @Test
    void a_crop_must_fit_inside_the_photo() {
        assertThatCode(() -> new Crop(0, 0, 100, 100)).doesNotThrowAnyException();
        assertThatCode(() -> new Crop(25.5, 10, 74.5, 90)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new Crop(50, 0, 60, 50)).isInstanceOf(InvalidCorrectionException.class);   // se sale por la derecha
        assertThatThrownBy(() -> new Crop(0, 50, 50, 60)).isInstanceOf(InvalidCorrectionException.class);   // se sale por abajo
        assertThatThrownBy(() -> new Crop(10, 10, 0, 20)).isInstanceOf(InvalidCorrectionException.class);   // sin anchura
        assertThatThrownBy(() -> new Crop(-1, 0, 50, 50)).isInstanceOf(InvalidCorrectionException.class);
        assertThatThrownBy(() -> new Crop(Double.NaN, 0, 50, 50)).isInstanceOf(InvalidCorrectionException.class);
    }

    // ------------------------------------------------------------------ visibilidad

    @Test
    void who_can_see_it() {
        Correction open = newCorrection();
        UUID otherCorrector = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        assertThat(open.isVisibleTo(ana, false, false)).isTrue();             // la autora
        assertThat(open.isVisibleTo(angel, true, false)).isTrue();            // cualquier corrector, mientras está sin coger
        assertThat(open.isVisibleTo(stranger, false, false)).isFalse();       // otra alumna: no
        assertThat(open.isVisibleTo(stranger, false, true)).isTrue();         // un administrador: siempre

        open.accept(angel, NOW);

        assertThat(open.isVisibleTo(angel, true, false)).isTrue();            // el asignado
        assertThat(open.isVisibleTo(otherCorrector, true, false)).isFalse();  // otro corrector, una vez cogida: no
        assertThat(open.isVisibleTo(ana, false, false)).isTrue();
    }
}
