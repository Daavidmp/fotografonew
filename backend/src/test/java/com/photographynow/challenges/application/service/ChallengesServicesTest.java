package com.photographynow.challenges.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.domain.AlreadySubmittedException;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import com.photographynow.challenges.domain.ChallengeLockedException;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.ChallengeStateException;
import com.photographynow.challenges.domain.ChallengeStatus;
import com.photographynow.challenges.domain.PhotoNotAvailableException;
import com.photographynow.challenges.domain.StaffOnlyException;
import com.photographynow.challenges.domain.Submission;
import com.photographynow.challenges.domain.Tip;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChallengesServicesTest {

    private final ChallengesTestKit kit = new ChallengesTestKit();
    private final Paging firstPage = Paging.of(0, 20);

    private static final Actor STAFF_ACTOR = new Actor(UUID.randomUUID(), true);
    private static final Actor STUDENT_ACTOR = new Actor(UUID.randomUUID(), false);

    private static Challenge.Content content(String title) {
        return new Challenge.Content(title, "Descripción", ChallengeCategory.STREET, 1, 30, 20, null, null,
                List.of(new Tip("LIGHT", "Luz", "Busca la hora dorada")));
    }

    // ------------------------------------------------------------------ catálogo

    @Test
    void the_catalog_shows_only_published_challenges_with_locked_and_submitted_flags() {
        Challenge open = kit.published("Abierto", 1, 10);
        Challenge locked = kit.published("Difícil", 5, 10);
        kit.manage.create(STAFF_ACTOR, content("Borrador"));   // sigue en borrador
        kit.levels.levels.put(kit.ana, 2);
        UUID photo = kit.photos.photoOf(kit.ana);
        kit.submit.submit(kit.ana, open.id(), photo);

        List<ChallengeView> views = kit.browse.list(kit.ana, null, firstPage);

        assertThat(views).extracting(v -> v.challenge().id()).containsExactly(open.id(), locked.id());
        assertThat(views.get(0).locked()).isFalse();
        assertThat(views.get(0).submitted()).isTrue();
        assertThat(views.get(1).locked()).isTrue();
        assertThat(views.get(1).submitted()).isFalse();
    }

    @Test
    void detail_of_a_draft_does_not_exist_for_students() {
        Challenge draft = kit.manage.create(STAFF_ACTOR, content("Borrador"));

        assertThatThrownBy(() -> kit.browse.get(kit.ana, draft.id())).isInstanceOf(ChallengeNotFoundException.class);
        assertThatThrownBy(() -> kit.browse.get(kit.ana, UUID.randomUUID())).isInstanceOf(ChallengeNotFoundException.class);
    }

    // ------------------------------------------------------------------ envío

    @Test
    void a_valid_submission_asks_progress_for_the_xp_once_and_stores_what_was_granted() {
        Challenge challenge = kit.published("Calle", 1, 40);
        UUID photo = kit.photos.photoOf(kit.ana);

        Submission submission = kit.submit.submit(kit.ana, challenge.id(), photo);

        assertThat(submission.xpAwarded()).isEqualTo(40);
        assertThat(kit.rewards.xpCalls).containsExactly(new ChallengesTestKit.RecordingRewards.XpCall(kit.ana, submission.id(), 40));
        assertThat(kit.rewards.activity).containsExactly(kit.ana);
        assertThat(kit.rewards.badges).isEmpty();   // sin consejo de luz no hay insignia
        assertThat(kit.store.submissions).extracting(Submission::xpAwarded).containsExactly(40);
    }

    @Test
    void xp_already_granted_is_stored_as_zero() {
        Challenge challenge = kit.published("Calle", 1, 40);
        kit.rewards.alreadyAwarded = true;

        Submission submission = kit.submit.submit(kit.ana, challenge.id(), kit.photos.photoOf(kit.ana));

        assertThat(submission.xpAwarded()).isZero();
        assertThat(kit.store.submissions).extracting(Submission::xpAwarded).containsExactly(0);
    }

    @Test
    void a_challenge_with_a_light_tip_grants_the_natural_light_badge() {
        Challenge light = kit.published("Luz", 1, 10, new Tip("LIGHT", "Hora dorada", "Sal al atardecer"));
        Challenge other = kit.published("Marco", 1, 10, new Tip("FRAMING", "Regla de tercios", "Divide"));

        kit.submit.submit(kit.ana, other.id(), kit.photos.photoOf(kit.ana));
        assertThat(kit.rewards.badges).isEmpty();
        kit.submit.submit(kit.ana, light.id(), kit.photos.photoOf(kit.ana));

        assertThat(kit.rewards.badges).containsExactly("NATURAL_LIGHT");
    }

    @Test
    void a_locked_challenge_cannot_be_submitted_and_nothing_is_requested() {
        Challenge hard = kit.published("Difícil", 3, 50);
        kit.levels.levels.put(kit.ana, 2);

        assertThatThrownBy(() -> kit.submit.submit(kit.ana, hard.id(), kit.photos.photoOf(kit.ana)))
                .isInstanceOf(ChallengeLockedException.class);
        kit.levels.levels.put(kit.ana, 3);
        assertThat(kit.submit.submit(kit.ana, hard.id(), kit.photos.photoOf(kit.ana)).xpAwarded()).isEqualTo(50);
    }

    @Test
    void someone_elses_deleted_or_missing_photos_are_rejected_the_same_way() {
        Challenge challenge = kit.published("Calle", 1, 10);
        UUID others = kit.photos.photoOf(kit.luis);
        UUID deleted = kit.photos.photoOf(kit.ana);
        kit.photos.deleted.add(deleted);

        for (UUID photo : List.of(others, deleted, UUID.randomUUID())) {
            assertThatThrownBy(() -> kit.submit.submit(kit.ana, challenge.id(), photo)).isInstanceOf(PhotoNotAvailableException.class);
        }
        assertThat(kit.store.submissions).isEmpty();
        assertThat(kit.rewards.xpCalls).isEmpty();
    }

    @Test
    void submitting_a_draft_or_unknown_challenge_is_not_found() {
        Challenge draft = kit.manage.create(STAFF_ACTOR, content("Borrador"));
        UUID photo = kit.photos.photoOf(kit.ana);

        assertThatThrownBy(() -> kit.submit.submit(kit.ana, draft.id(), photo)).isInstanceOf(ChallengeNotFoundException.class);
        assertThatThrownBy(() -> kit.submit.submit(kit.ana, UUID.randomUUID(), photo)).isInstanceOf(ChallengeNotFoundException.class);
    }

    @Test
    void the_second_submission_of_the_same_challenge_conflicts_and_does_not_ask_for_more_xp() {
        Challenge challenge = kit.published("Calle", 1, 40);
        kit.submit.submit(kit.ana, challenge.id(), kit.photos.photoOf(kit.ana));

        assertThatThrownBy(() -> kit.submit.submit(kit.ana, challenge.id(), kit.photos.photoOf(kit.ana)))
                .isInstanceOf(AlreadySubmittedException.class);
        assertThat(kit.rewards.xpCalls).hasSize(1);
        // otra persona sí puede
        kit.submit.submit(kit.luis, challenge.id(), kit.photos.photoOf(kit.luis));
        assertThat(kit.rewards.xpCalls).hasSize(2);
    }

    @Test
    void my_submissions_carry_a_link_to_the_photo_or_none_if_it_is_gone() {
        Challenge challenge = kit.published("Calle", 1, 10);
        UUID photo = kit.photos.photoOf(kit.ana);
        kit.submit.submit(kit.ana, challenge.id(), photo);

        var views = kit.listMine.list(kit.ana, firstPage);
        assertThat(views).hasSize(1);
        assertThat(views.get(0).challengeTitle()).isEqualTo("Calle");
        assertThat(views.get(0).photo().url()).isEqualTo("https://files.test/" + photo);

        kit.photos.deleted.add(photo);
        assertThat(kit.listMine.list(kit.ana, firstPage).get(0).photo()).isNull();
        assertThat(kit.listMine.list(kit.luis, firstPage)).isEmpty();
    }

    // ------------------------------------------------------------------ reto del día

    @Test
    void the_explicit_daily_challenge_wins_over_the_calendar() {
        kit.published("Uno", 1, 10);
        Challenge chosen = kit.published("Elegido", 1, 10);
        kit.setDaily.set(STAFF_ACTOR, LocalDate.of(2026, 12, 15), chosen.id());

        assertThat(kit.daily.today(kit.ana).challenge().id()).isEqualTo(chosen.id());
    }

    @Test
    void without_a_row_the_choice_is_deterministic_by_day_of_year_among_unlocked_published_ones() {
        Challenge a = kit.published("A", 1, 10);
        Challenge b = kit.published("B", 1, 10);
        Challenge c = kit.published("C", 1, 10);
        kit.published("Bloqueado", 9, 10);   // no cuenta: el nivel de Ana es 1
        List<UUID> sorted = List.of(a.id(), b.id(), c.id()).stream().sorted(Comparator.naturalOrder()).toList();
        int dayOfYear = LocalDate.of(2026, 12, 15).getDayOfYear();

        UUID first = kit.daily.today(kit.ana).challenge().id();
        UUID second = kit.daily.today(kit.ana).challenge().id();

        assertThat(first).isEqualTo(sorted.get(dayOfYear % 3)).isEqualTo(second);
        assertThat(kit.store.dailies).isEmpty();   // no escribe
    }

    @Test
    void the_calendar_day_follows_the_utc_clock() {
        ChallengesTestKit tomorrow = new ChallengesTestKit(Instant.parse("2026-12-16T00:30:00Z"));
        Challenge a = tomorrow.published("A", 1, 10);
        Challenge b = tomorrow.published("B", 1, 10);
        List<UUID> sorted = List.of(a.id(), b.id()).stream().sorted(Comparator.naturalOrder()).toList();

        assertThat(tomorrow.daily.today(tomorrow.ana).challenge().id())
                .isEqualTo(sorted.get(LocalDate.of(2026, 12, 16).getDayOfYear() % 2));
    }

    @Test
    void no_daily_challenge_when_nothing_is_published() {
        kit.manage.create(STAFF_ACTOR, content("Borrador"));

        assertThatThrownBy(() -> kit.daily.today(kit.ana)).isInstanceOf(ChallengeNotFoundException.class);
    }

    @Test
    void only_published_challenges_can_be_set_as_daily() {
        Challenge draft = kit.manage.create(STAFF_ACTOR, content("Borrador"));

        assertThatThrownBy(() -> kit.setDaily.set(STAFF_ACTOR, LocalDate.of(2026, 12, 15), draft.id()))
                .isInstanceOf(ChallengeNotFoundException.class);
        assertThatThrownBy(() -> kit.setDaily.set(STUDENT_ACTOR, LocalDate.of(2026, 12, 15), draft.id()))
                .isInstanceOf(StaffOnlyException.class);
    }

    // ------------------------------------------------------------------ gestión

    @Test
    void management_is_for_staff_only() {
        assertThatThrownBy(() -> kit.manage.create(STUDENT_ACTOR, content("X"))).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.manage.listAll(STUDENT_ACTOR, firstPage)).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.status.publish(STUDENT_ACTOR, UUID.randomUUID())).isInstanceOf(StaffOnlyException.class);
        assertThatThrownBy(() -> kit.status.archive(STUDENT_ACTOR, UUID.randomUUID())).isInstanceOf(StaffOnlyException.class);
    }

    @Test
    void create_publish_archive_follow_the_lifecycle() {
        Challenge created = kit.manage.create(STAFF_ACTOR, content("Ciclo"));
        assertThat(created.status()).isEqualTo(ChallengeStatus.DRAFT);

        kit.status.publish(STAFF_ACTOR, created.id());
        assertThat(kit.store.challenges.get(created.id()).status()).isEqualTo(ChallengeStatus.PUBLISHED);
        assertThatThrownBy(() -> kit.status.publish(STAFF_ACTOR, created.id())).isInstanceOf(ChallengeStateException.class);

        kit.status.archive(STAFF_ACTOR, created.id());
        assertThat(kit.store.challenges.get(created.id()).status()).isEqualTo(ChallengeStatus.ARCHIVED);
        assertThatThrownBy(() -> kit.status.archive(STAFF_ACTOR, created.id())).isInstanceOf(ChallengeStateException.class);
        assertThatThrownBy(() -> kit.status.publish(STAFF_ACTOR, created.id())).isInstanceOf(ChallengeStateException.class);
        assertThatThrownBy(() -> kit.status.publish(STAFF_ACTOR, UUID.randomUUID())).isInstanceOf(ChallengeNotFoundException.class);
    }

    @Test
    void update_replaces_content_and_tips_but_keeps_state() {
        Challenge created = kit.manage.create(STAFF_ACTOR, content("Antes"));
        kit.status.publish(STAFF_ACTOR, created.id());

        Challenge updated = kit.manage.update(STAFF_ACTOR, created.id(), new Challenge.Content("Después", "Nueva", ChallengeCategory.NIGHT,
                2, 99, null, null, null, List.of(new Tip(null, "Trípode", "Usa uno"))));

        assertThat(updated.title()).isEqualTo("Después");
        assertThat(updated.status()).isEqualTo(ChallengeStatus.PUBLISHED);
        assertThat(kit.store.challenges.get(created.id()).content().tips()).extracting(Tip::title).containsExactly("Trípode");
        assertThatThrownBy(() -> kit.manage.update(STAFF_ACTOR, UUID.randomUUID(), content("X"))).isInstanceOf(ChallengeNotFoundException.class);
    }
}
