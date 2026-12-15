package com.photographynow.progress.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LevelAndStreakTest {

    private static final LevelTable TABLE = new LevelTable(List.of(
            new Level(3, "Aficionado", 800), new Level(1, "Principiante", 0), new Level(2, "Aprendiz", 300)));

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);

    @Test
    void level_is_the_highest_whose_minimum_is_reached() {
        assertThat(TABLE.levelFor(0).number()).isEqualTo(1);
        assertThat(TABLE.levelFor(299).number()).isEqualTo(1);
        assertThat(TABLE.levelFor(300).number()).isEqualTo(2);
        assertThat(TABLE.levelFor(799).number()).isEqualTo(2);
        assertThat(TABLE.levelFor(100_000).number()).isEqualTo(3);
    }

    @Test
    void next_level_is_empty_at_the_top() {
        assertThat(TABLE.nextAfter(TABLE.levelFor(0)).orElseThrow().minXp()).isEqualTo(300);
        assertThat(TABLE.nextAfter(TABLE.levelFor(900))).isEmpty();
    }

    @Test
    void an_empty_table_means_level_one() {
        assertThat(new LevelTable(List.of()).levelFor(500).number()).isEqualTo(1);
    }

    @Test
    void streak_counts_consecutive_days_ending_today() {
        assertThat(Streak.current(List.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2)), TODAY)).isEqualTo(3);
    }

    @Test
    void streak_is_not_broken_if_today_has_no_activity_yet() {
        assertThat(Streak.current(List.of(TODAY.minusDays(1), TODAY.minusDays(2)), TODAY)).isEqualTo(2);
    }

    @Test
    void streak_is_zero_after_a_missed_day_and_stops_at_gaps() {
        assertThat(Streak.current(List.of(TODAY.minusDays(2), TODAY.minusDays(3)), TODAY)).isZero();
        assertThat(Streak.current(List.of(TODAY, TODAY.minusDays(2)), TODAY)).isEqualTo(1);
        assertThat(Streak.current(List.of(), TODAY)).isZero();
    }
}
