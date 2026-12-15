package com.photographynow.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.progress.application.port.in.AwardBadgeUseCase;
import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.AwardXpUseCase.AwardResult;
import com.photographynow.progress.application.port.in.AwardXpUseCase.Source;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import com.photographynow.progress.application.port.in.UserLevelUseCase;
import com.photographynow.progress.application.port.out.ProgressNotifierPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.Level;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Recorrido completo del progreso: puertos públicos → PostgreSQL real → API HTTP.
 * El puerto de avisos se sustituye por uno que los apunta, para no depender del contexto de notificaciones.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ProgressApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    /** Sustituye al adaptador real de notificaciones. */
    @TestConfiguration
    static class FakeNotifierConfig {
        @Bean
        @Primary
        RecordingNotifier recordingNotifier() {
            return new RecordingNotifier();
        }
    }

    static class RecordingNotifier implements ProgressNotifierPort {
        final List<String> sent = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void badgeAwarded(UUID userId, Badge badge) {
            sent.add(userId + ":BADGE_AWARDED:" + badge.code());
        }

        @Override
        public void levelUp(UUID userId, Level level) {
            sent.add(userId + ":LEVEL_UP:" + level.number());
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired AwardXpUseCase awardXp;
    @Autowired UserLevelUseCase userLevel;
    @Autowired RecordActivityUseCase recordActivity;
    @Autowired AwardBadgeUseCase awardBadge;
    @Autowired RecordingNotifier notifier;

    private record User(UUID id, String token) {
    }

    @Test
    void without_xp_you_are_level_one() throws Exception {
        User ana = newUser();

        assertThat(userLevel.levelOf(ana.id())).isEqualTo(1);
        assertThat(userLevel.levelOf(UUID.randomUUID())).isEqualTo(1);
        mvc.perform(get("/api/progress/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalXp").value(0))
                .andExpect(jsonPath("$.level.number").value(1))
                .andExpect(jsonPath("$.level.name").value("Principiante"))
                .andExpect(jsonPath("$.level.minXp").value(0))
                .andExpect(jsonPath("$.level.nextLevelMinXp").value(300))
                .andExpect(jsonPath("$.xpToNextLevel").value(300))
                .andExpect(jsonPath("$.streakDays").value(0))
                .andExpect(jsonPath("$.badges", hasSize(0)))
                .andExpect(jsonPath("$.availableBadges", hasSize(6)));
    }

    @Test
    void award_is_idempotent_and_non_positive_amounts_are_ignored() throws Exception {
        User ana = newUser();
        UUID lesson = UUID.randomUUID();

        assertThat(awardXp.award(ana.id(), Source.LESSON, lesson, 50)).isEqualTo(new AwardResult(true, 50, 1));
        assertThat(awardXp.award(ana.id(), Source.LESSON, lesson, 50)).isEqualTo(new AwardResult(false, 50, 1));
        assertThat(awardXp.award(ana.id(), Source.LESSON, UUID.randomUUID(), 0).awarded()).isFalse();
        assertThat(awardXp.award(ana.id(), Source.LESSON, UUID.randomUUID(), -4).awarded()).isFalse();
        // el mismo id de origen con otro tipo de origen es otro logro
        assertThat(awardXp.award(ana.id(), Source.CHALLENGE, lesson, 20).totalXp()).isEqualTo(70);
    }

    @Test
    void simultaneous_awards_with_the_same_source_add_up_only_once() throws Exception {
        User ana = newUser();
        UUID source = UUID.randomUUID();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<AwardResult>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return awardXp.award(ana.id(), Source.CORRECTION, source, 40);
                }));
            }
            start.countDown();
            int winners = 0;
            for (Future<AwardResult> f : futures) {
                if (f.get(30, TimeUnit.SECONDS).awarded()) {
                    winners++;
                }
            }
            assertThat(winners).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }

        assertThat(jdbc.queryForObject("SELECT COALESCE(SUM(amount),0) FROM xp_events WHERE user_id = ?", Integer.class, ana.id()))
                .isEqualTo(40);
    }

    @Test
    void crossing_a_level_threshold_raises_the_level_and_notifies() throws Exception {
        User ana = newUser();

        assertThat(awardXp.award(ana.id(), Source.LESSON, UUID.randomUUID(), 299).level()).isEqualTo(1);
        assertThat(notifier.sent).noneMatch(s -> s.startsWith(ana.id() + ":LEVEL_UP"));

        assertThat(awardXp.award(ana.id(), Source.LESSON, UUID.randomUUID(), 1).level()).isEqualTo(2);
        assertThat(userLevel.levelOf(ana.id())).isEqualTo(2);
        assertThat(notifier.sent).contains(ana.id() + ":LEVEL_UP:2");

        mvc.perform(get("/api/progress/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.totalXp").value(300))
                .andExpect(jsonPath("$.level.number").value(2))
                .andExpect(jsonPath("$.level.nextLevelMinXp").value(800))
                .andExpect(jsonPath("$.xpToNextLevel").value(500))
                .andExpect(jsonPath("$.streakDays").value(1)); // ganar XP cuenta como actividad de hoy
    }

    @Test
    void level_five_grants_its_badge_and_the_top_level_has_no_next() throws Exception {
        User ana = newUser();

        awardXp.award(ana.id(), Source.REFERENCE, UUID.randomUUID(), 5000);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_badges WHERE user_id = ? AND badge_code = 'LEVEL_5'", Integer.class, ana.id()))
                .isEqualTo(1);
        assertThat(notifier.sent).contains(ana.id() + ":BADGE_AWARDED:LEVEL_5");
        mvc.perform(get("/api/progress/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.level.number").value(6))
                .andExpect(jsonPath("$.level.nextLevelMinXp").value(nullValue()))
                .andExpect(jsonPath("$.xpToNextLevel").value(nullValue()))
                .andExpect(jsonPath("$.badges", hasSize(1)))
                .andExpect(jsonPath("$.badges[0].code").value("LEVEL_5"))
                .andExpect(jsonPath("$.badges[0].awardedAt").exists())
                .andExpect(jsonPath("$.availableBadges", hasSize(5)));
    }

    @Test
    void seven_days_in_a_row_grant_streak_7() throws Exception {
        User ana = newUser();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int i = 1; i <= 5; i++) {
            jdbc.update("INSERT INTO activity_days (user_id, day) VALUES (?, ?)", ana.id(), today.minusDays(i));
        }

        recordActivity.recordToday(ana.id()); // 6 días seguidos
        assertThat(badgeCount(ana, "STREAK_7")).isZero();

        jdbc.update("INSERT INTO activity_days (user_id, day) VALUES (?, ?)", ana.id(), today.minusDays(6));
        recordActivity.recordToday(ana.id()); // 7 días
        recordActivity.recordToday(ana.id()); // repetir el mismo día no cambia nada

        assertThat(badgeCount(ana, "STREAK_7")).isEqualTo(1);
        assertThat(notifier.sent.stream().filter(s -> s.equals(ana.id() + ":BADGE_AWARDED:STREAK_7"))).hasSize(1);
        mvc.perform(get("/api/progress/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.streakDays").value(7));
    }

    @Test
    void a_broken_streak_does_not_grant_the_badge() throws Exception {
        User ana = newUser();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int i = 2; i <= 8; i++) { // falta ayer
            jdbc.update("INSERT INTO activity_days (user_id, day) VALUES (?, ?)", ana.id(), today.minusDays(i));
        }

        recordActivity.recordToday(ana.id());

        assertThat(badgeCount(ana, "STREAK_7")).isZero();
        mvc.perform(get("/api/progress/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.streakDays").value(1));
    }

    @Test
    void awarding_a_badge_is_idempotent_and_unknown_codes_return_false() throws Exception {
        User ana = newUser();

        assertThat(awardBadge.award(ana.id(), "FIRST_PHOTO")).isTrue();
        assertThat(awardBadge.award(ana.id(), "FIRST_PHOTO")).isFalse();
        assertThat(awardBadge.award(ana.id(), "NO_EXISTE")).isFalse();
        assertThat(badgeCount(ana, "FIRST_PHOTO")).isEqualTo(1);
        assertThat(notifier.sent.stream().filter(s -> s.equals(ana.id() + ":BADGE_AWARDED:FIRST_PHOTO"))).hasSize(1);
    }

    @Test
    void the_xp_ledger_is_paged_newest_first() throws Exception {
        User ana = newUser();
        for (int amount = 1; amount <= 5; amount++) {
            awardXp.award(ana.id(), Source.LESSON, UUID.randomUUID(), amount);
        }

        mvc.perform(get("/api/progress/me/xp?page=0&size=2").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].amount").value(5))
                .andExpect(jsonPath("$[0].sourceType").value("LESSON"))
                .andExpect(jsonPath("$[1].amount").value(4));
        mvc.perform(get("/api/progress/me/xp?page=2&size=2").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(1));
        // tamaños absurdos se acotan en vez de fallar
        mvc.perform(get("/api/progress/me/xp?size=100000").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));
    }

    @Test
    void endpoints_require_a_token() throws Exception {
        mvc.perform(get("/api/progress/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/progress/me/xp")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ ayudas

    private int badgeCount(User user, String code) {
        return jdbc.queryForObject("SELECT count(*) FROM user_badges WHERE user_id = ? AND badge_code = ?", Integer.class, user.id(), code);
    }

    private User newUser() throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}")).andExpect(status().isCreated());
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(UUID.fromString(id), token);
    }
}
