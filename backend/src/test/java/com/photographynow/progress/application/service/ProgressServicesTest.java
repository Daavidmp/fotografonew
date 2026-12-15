package com.photographynow.progress.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.photographynow.progress.application.MyProgress;
import com.photographynow.progress.application.Paging;
import com.photographynow.progress.application.port.in.AwardXpUseCase.AwardResult;
import com.photographynow.progress.application.port.in.AwardXpUseCase.Source;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgressServicesTest {

    private final FakeProgress fake = new FakeProgress();
    private final UUID ana = UUID.randomUUID();

    @Test
    void a_user_without_xp_is_level_one() {
        assertThat(new UserLevelService(fake, fake).levelOf(ana)).isEqualTo(1);
    }

    @Test
    void award_is_idempotent_per_source() {
        UUID lesson = UUID.randomUUID();
        AwardResult first = fake.awardXp().award(ana, Source.LESSON, lesson, 50);
        AwardResult second = fake.awardXp().award(ana, Source.LESSON, lesson, 50);

        assertThat(first).isEqualTo(new AwardResult(true, 50, 1));
        assertThat(second).isEqualTo(new AwardResult(false, 50, 1));
        // el mismo id con otro origen sí es otro logro
        assertThat(fake.awardXp().award(ana, Source.CHALLENGE, lesson, 10).awarded()).isTrue();
    }

    @Test
    void non_positive_amounts_do_nothing() {
        assertThat(fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), 0).awarded()).isFalse();
        assertThat(fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), -5).awarded()).isFalse();
        assertThat(fake.entries).isEmpty();
        assertThat(fake.days).isEmpty();
    }

    @Test
    void crossing_a_level_notifies_once_and_counts_as_activity() {
        fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), 100);
        assertThat(fake.notifications).isEmpty();

        AwardResult result = fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), 250);

        assertThat(result.level()).isEqualTo(2);
        assertThat(fake.notifications).containsExactly("LEVEL:2");
        assertThat(fake.days).containsExactly(ana + "|" + FakeProgress.TODAY);
    }

    @Test
    void reaching_level_five_grants_the_badge() {
        AwardResult result = fake.awardXp().award(ana, Source.REFERENCE, UUID.randomUUID(), 3000);

        assertThat(result.level()).isEqualTo(5);
        assertThat(fake.earned).contains(ana + "|LEVEL_5");
        assertThat(fake.notifications).contains("BADGE:LEVEL_5", "LEVEL:5");
    }

    @Test
    void seven_consecutive_days_grant_streak_7() {
        for (int i = 1; i <= 5; i++) {
            fake.record(ana, FakeProgress.TODAY.minusDays(i));
        }
        fake.recordActivity().recordToday(ana);
        assertThat(fake.earned).doesNotContain(ana + "|STREAK_7"); // 6 días

        fake.record(ana, FakeProgress.TODAY.minusDays(6));
        fake.recordActivity().recordToday(ana);
        assertThat(fake.earned).contains(ana + "|STREAK_7");
        assertThat(fake.notifications).containsExactly("BADGE:STREAK_7");
    }

    @Test
    void awarding_a_badge_is_idempotent_and_unknown_codes_are_false() {
        var service = new AwardBadgeService(fake.granter());

        assertThat(service.award(ana, "FIRST_PHOTO")).isTrue();
        assertThat(service.award(ana, "FIRST_PHOTO")).isFalse();
        assertThat(service.award(ana, "NOPE")).isFalse();
        assertThat(fake.notifications).containsExactly("BADGE:FIRST_PHOTO");
    }

    @Test
    void my_progress_summarises_level_streak_and_badges() {
        fake.record(ana, FakeProgress.TODAY.minusDays(1));
        fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), 300);
        fake.granter().grant(ana, "FIRST_PHOTO");

        MyProgress p = new GetMyProgressService(fake, fake, fake, fake, FakeProgress.CLOCK).get(ana);

        assertThat(p.totalXp()).isEqualTo(300);
        assertThat(p.level().number()).isEqualTo(2);
        assertThat(p.nextLevel().minXp()).isEqualTo(800);
        assertThat(p.xpToNextLevel()).isEqualTo(500);
        assertThat(p.streakDays()).isEqualTo(2);
        assertThat(p.badges()).extracting(b -> b.badge().code()).containsExactly("FIRST_PHOTO");
        assertThat(p.availableBadges()).extracting(b -> b.code()).containsExactlyInAnyOrder("STREAK_7", "LEVEL_5");
    }

    @Test
    void at_the_top_level_there_is_no_next_level() {
        fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), 4000);

        MyProgress p = new GetMyProgressService(fake, fake, fake, fake, FakeProgress.CLOCK).get(ana);

        assertThat(p.nextLevel()).isNull();
        assertThat(p.xpToNextLevel()).isNull();
    }

    @Test
    void history_is_newest_first_and_paged() {
        for (int i = 1; i <= 5; i++) {
            fake.awardXp().award(ana, Source.LESSON, UUID.randomUUID(), i);
        }
        var service = new ListXpHistoryService(fake);

        assertThat(service.list(ana, new Paging(0, 2))).extracting(e -> e.amount()).containsExactly(5, 4);
        assertThat(service.list(ana, new Paging(2, 2))).extracting(e -> e.amount()).containsExactly(1);
    }

    @Test
    void paging_is_bounded() {
        assertThat(new Paging(-3, 5000)).isEqualTo(new Paging(0, 100));
        assertThat(Paging.of(null, null)).isEqualTo(new Paging(0, 20));
    }
}
