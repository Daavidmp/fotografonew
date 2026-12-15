package com.photographynow.corrections.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListCorrectionsServiceTest {

    private final CorrectionsTestKit kit = new CorrectionsTestKit();

    private Correction requestBy(UUID student) {
        kit.clock.advance(Duration.ofMinutes(1));   // cada petición, un minuto después de la anterior
        return kit.requestBy(student);
    }

    // ------------------------------------------------------------------ mis correcciones

    @Test
    void a_student_sees_only_her_own_requests_newest_first() {
        Correction first = requestBy(kit.ana);
        Correction second = requestBy(kit.ana);
        requestBy(kit.luis);

        List<Correction> mine = kit.listMine.list(kit.ana, Paging.of(0, 10));

        assertThat(mine).extracting(Correction::id).containsExactly(second.id(), first.id());
    }

    @Test
    void paging_splits_the_results_and_caps_the_page_size() {
        for (int i = 0; i < 5; i++) {
            requestBy(kit.ana);
        }

        assertThat(kit.listMine.list(kit.ana, Paging.of(0, 2))).hasSize(2);
        assertThat(kit.listMine.list(kit.ana, Paging.of(2, 2))).hasSize(1);
        assertThat(kit.listMine.list(kit.ana, Paging.of(9, 2))).isEmpty();
        assertThat(Paging.of(0, 100_000).size()).isEqualTo(Paging.MAX_SIZE);
        assertThat(Paging.of(-3, 0)).isEqualTo(new Paging(0, Paging.DEFAULT_SIZE));
    }

    // ------------------------------------------------------------------ cola de correctores

    @Test
    void the_queue_lists_open_requests_oldest_first() {
        Correction oldest = requestBy(kit.ana);
        Correction newest = requestBy(kit.luis);

        assertThat(kit.queue.queue(kit.angel, Paging.of(0, 10))).extracting(Correction::id)
                .containsExactly(oldest.id(), newest.id());
    }

    @Test
    void the_queue_leaves_out_requests_that_were_taken_or_cancelled() {
        Correction taken = requestBy(kit.ana);
        Correction cancelled = requestBy(kit.ana);
        Correction open = requestBy(kit.luis);
        kit.accept.accept(kit.angel, taken.id());
        kit.cancel.cancel(kit.ana, cancelled.id());

        assertThat(kit.queue.queue(kit.marta, Paging.of(0, 10))).extracting(Correction::id).containsExactly(open.id());
    }

    @Test
    void a_corrector_never_sees_their_own_requests_in_the_queue() {
        Correction own = requestBy(kit.angel.userId());
        Correction other = requestBy(kit.ana);

        assertThat(kit.queue.queue(kit.angel, Paging.of(0, 10))).extracting(Correction::id)
                .containsExactly(other.id()).doesNotContain(own.id());
    }

    @Test
    void students_cannot_see_the_queue() {
        Actor student = new Actor(kit.ana, false, false);

        assertThatThrownBy(() -> kit.queue.queue(student, Paging.of(0, 10))).isInstanceOf(NotAllowedToCorrectException.class);
    }

    @Test
    void admins_can_see_the_queue() {
        requestBy(kit.ana);

        assertThat(kit.queue.queue(kit.admin, Paging.of(0, 10))).hasSize(1);
    }
}
