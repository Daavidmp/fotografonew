package com.photographynow.plans;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.plans.application.port.in.ActivateSubscriptionUseCase;
import com.photographynow.plans.application.port.in.ExpireSubscriptionsUseCase;
import com.photographynow.plans.application.port.in.PremiumAccessUseCase;
import com.photographynow.plans.domain.BillingInterval;
import java.util.ArrayList;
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
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Recorrido completo de planes y suscripciones: HTTP → seguridad → casos de uso → PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PlansApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PremiumAccessUseCase premiumAccess;
    @Autowired ActivateSubscriptionUseCase activate;
    @Autowired ExpireSubscriptionsUseCase expire;

    private record User(String id, String token) {
        UUID uuid() {
            return UUID.fromString(id);
        }
    }

    // ------------------------------------------------------------------ catálogo

    @Test
    void the_catalogue_lists_the_active_plans_with_their_prices() throws Exception {
        User ana = newUser();

        mvc.perform(get("/api/plans").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].code", hasItems("FREE", "PREMIUM")))
                .andExpect(jsonPath("$[0].code").value("FREE"))
                .andExpect(jsonPath("$[0].dailyCorrectionQuota").value(1))
                .andExpect(jsonPath("$[1].code").value("PREMIUM"))
                .andExpect(jsonPath("$[1].monthlyPriceCents").value(1999))
                .andExpect(jsonPath("$[1].yearlyPriceCents").value(21000))
                .andExpect(jsonPath("$[1].dailyCorrectionQuota").value(nullValue()))
                .andExpect(jsonPath("$[1].allLessons").value(true))
                .andExpect(jsonPath("$[1].trialDays").value(7));
    }

    @Test
    void everything_needs_a_token() throws Exception {
        mvc.perform(get("/api/plans")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/subscriptions/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/subscriptions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"planCode\":\"PREMIUM\",\"interval\":\"MONTH\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/subscriptions/me/cancel")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ ver la mía

    @Test
    void without_a_subscription_me_is_the_free_plan_never_a_404() throws Exception {
        User ana = newUser();

        mvc.perform(get("/api/subscriptions/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planCode").value("FREE"))
                .andExpect(jsonPath("$.id").value(nullValue()))
                .andExpect(jsonPath("$.status").value(nullValue()))
                .andExpect(jsonPath("$.premium").value(false))
                .andExpect(jsonPath("$.dailyCorrectionQuota").value(1))
                .andExpect(jsonPath("$.adFree").value(false));
    }

    // ------------------------------------------------------------------ empezar

    @Test
    void a_student_starts_the_free_trial_of_premium() throws Exception {
        User ana = newUser();

        start(ana, "PREMIUM", "MONTH")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.planCode").value("PREMIUM"))
                .andExpect(jsonPath("$.status").value("TRIALING"))
                .andExpect(jsonPath("$.interval").value("MONTH"))
                .andExpect(jsonPath("$.trialEndsAt").isNotEmpty())
                .andExpect(jsonPath("$.cancelAtPeriodEnd").value(false))
                .andExpect(jsonPath("$.premium").value(true))
                .andExpect(jsonPath("$.dailyCorrectionQuota").value(nullValue()));

        mvc.perform(get("/api/subscriptions/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.planCode").value("PREMIUM"))
                .andExpect(jsonPath("$.status").value("TRIALING"));
        assertThat(jdbc.queryForObject(
                "SELECT trial_ends_at - current_period_start FROM subscriptions WHERE user_id = ?::uuid", String.class, ana.id()))
                .startsWith("7 days");
    }

    @Test
    void a_second_trial_is_refused_with_402_even_when_the_first_one_is_over() throws Exception {
        User ana = newUser();
        start(ana, "PREMIUM", "MONTH").andExpect(status().isCreated());
        backdate(ana);
        expire.expireDue();

        start(ana, "PREMIUM", "YEAR")
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.detail").value("El pago aún no está disponible"));
        assertThat(count(ana)).isEqualTo(1);
    }

    @Test
    void starting_while_having_a_live_subscription_is_a_409() throws Exception {
        User ana = newUser();
        start(ana, "PREMIUM", "MONTH").andExpect(status().isCreated());

        start(ana, "PREMIUM", "MONTH").andExpect(status().isConflict());
        assertThat(count(ana)).isEqualTo(1);
    }

    @Test
    void with_eight_simultaneous_requests_only_one_wins() throws Exception {
        User ana = newUser();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                results.add(pool.submit(() -> {
                    go.await();
                    return start(ana, "PREMIUM", "MONTH").andReturn().getResponse().getStatus();
                }));
            }
            go.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }

            assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
            assertThat(statuses.stream().filter(s -> s == 409).count()).isEqualTo(threads - 1);
            assertThat(count(ana)).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void invalid_requests_are_400_and_unknown_plans_404() throws Exception {
        User ana = newUser();

        start(ana, "FREE", "MONTH").andExpect(status().isBadRequest());
        start(ana, "NO_EXISTE", "MONTH").andExpect(status().isNotFound());
        start(ana, "PREMIUM", "WEEK").andExpect(status().isBadRequest());
        mvc.perform(post("/api/subscriptions").header("Authorization", "Bearer " + ana.token())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());

        jdbc.update("UPDATE plans SET active = false WHERE code = 'PREMIUM'");
        try {
            start(ana, "PREMIUM", "MONTH").andExpect(status().isNotFound());
        } finally {
            jdbc.update("UPDATE plans SET active = true WHERE code = 'PREMIUM'");
        }
        assertThat(count(ana)).isZero();
    }

    // ------------------------------------------------------------------ cancelar

    @Test
    void cancelling_keeps_it_live_and_repeating_it_changes_nothing() throws Exception {
        User ana = newUser();
        start(ana, "PREMIUM", "MONTH").andExpect(status().isCreated());

        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/subscriptions/me/cancel").header("Authorization", "Bearer " + ana.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.cancelAtPeriodEnd").value(true))
                    .andExpect(jsonPath("$.status").value("TRIALING"))
                    .andExpect(jsonPath("$.premium").value(true));
        }
        assertThat(premiumAccess.hasPremium(ana.uuid())).isTrue();
    }

    @Test
    void cancelling_without_a_live_subscription_is_a_404() throws Exception {
        User ana = newUser();

        mvc.perform(post("/api/subscriptions/me/cancel").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ caducidad

    @Test
    void the_expiry_job_expires_finished_trials_and_cancelled_ones_but_not_renewable_ones() throws Exception {
        User trial = newUser();
        User cancelled = newUser();
        User renewing = newUser();
        activate.activate(new ActivateSubscriptionUseCase.Command(cancelled.uuid(), "PREMIUM", BillingInterval.MONTH, null, null));
        mvc.perform(post("/api/subscriptions/me/cancel").header("Authorization", "Bearer " + cancelled.token()))
                .andExpect(status().isOk());
        activate.activate(new ActivateSubscriptionUseCase.Command(renewing.uuid(), "PREMIUM", BillingInterval.MONTH, null, null));
        start(trial, "PREMIUM", "MONTH").andExpect(status().isCreated());
        // activate da prueba a quien nunca la tuvo: las dos primeras también empiezan en TRIALING. Se pasan a ACTIVE.
        jdbc.update("UPDATE subscriptions SET status = 'ACTIVE', trial_ends_at = NULL WHERE user_id IN (?::uuid, ?::uuid)",
                cancelled.id(), renewing.id());

        expire.expireDue();
        assertThat(statusOf(trial)).isEqualTo("TRIALING");          // todavía no ha terminado nada
        assertThat(statusOf(cancelled)).isEqualTo("ACTIVE");

        backdate(trial);
        backdate(cancelled);
        backdate(renewing);
        assertThat(expire.expireDue()).isGreaterThanOrEqualTo(2);

        assertThat(statusOf(trial)).isEqualTo("EXPIRED");
        assertThat(statusOf(cancelled)).isEqualTo("EXPIRED");
        assertThat(statusOf(renewing)).isEqualTo("ACTIVE");         // a la espera de renovación
        mvc.perform(get("/api/subscriptions/me").header("Authorization", "Bearer " + trial.token()))
                .andExpect(jsonPath("$.planCode").value("FREE"));
    }

    @Test
    void a_finished_trial_does_not_block_a_new_subscription_while_the_job_is_pending() throws Exception {
        User ana = newUser();
        start(ana, "PREMIUM", "MONTH").andExpect(status().isCreated());
        backdate(ana);   // terminó, pero el job horario aún no ha pasado

        mvc.perform(get("/api/subscriptions/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.planCode").value("FREE"));
        start(ana, "PREMIUM", "MONTH").andExpect(status().isPaymentRequired());   // sin 409 fantasma: ya usó su prueba
    }

    // ------------------------------------------------------------------ puertos públicos

    @Test
    void premium_and_quota_through_the_public_ports() throws Exception {
        User ana = newUser();
        User luis = newUser();

        assertThat(premiumAccess.hasPremium(ana.uuid())).isFalse();
        assertThat(premiumAccess.dailyCorrectionQuota(ana.uuid())).contains(1);

        start(ana, "PREMIUM", "MONTH").andExpect(status().isCreated());
        assertThat(premiumAccess.hasPremium(ana.uuid())).isTrue();
        assertThat(premiumAccess.dailyCorrectionQuota(ana.uuid())).isEmpty();
        assertThat(premiumAccess.hasPremium(luis.uuid())).isFalse();

        backdate(ana);
        assertThat(premiumAccess.hasPremium(ana.uuid())).isFalse();   // caducada, aunque el job no haya pasado
        assertThat(premiumAccess.dailyCorrectionQuota(ana.uuid())).contains(1);
        assertThat(premiumAccess.hasPremium(UUID.randomUUID())).isFalse();   // desconocida: sin excepción
    }

    @Test
    void activating_with_a_provider_records_it_and_cannot_duplicate_a_live_subscription() throws Exception {
        User ana = newUser();
        String providerId = "sub_" + UUID.randomUUID();

        var view = activate.activate(new ActivateSubscriptionUseCase.Command(
                ana.uuid(), "PREMIUM", BillingInterval.YEAR, com.photographynow.plans.domain.Provider.STRIPE, providerId));

        assertThat(view.premium()).isTrue();
        assertThat(jdbc.queryForObject("SELECT provider FROM subscriptions WHERE user_id = ?::uuid", String.class, ana.id()))
                .isEqualTo("STRIPE");
        org.junit.jupiter.api.Assertions.assertThrows(com.photographynow.plans.domain.AlreadySubscribedException.class,
                () -> activate.activate(new ActivateSubscriptionUseCase.Command(ana.uuid(), "PREMIUM", BillingInterval.MONTH, null, null)));
        mvc.perform(get("/api/subscriptions/me").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$.interval").value("YEAR"));
    }

    // ------------------------------------------------------------------ ayudas

    private ResultActions start(User user, String plan, String interval) throws Exception {
        return mvc.perform(post("/api/subscriptions").header("Authorization", "Bearer " + user.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"planCode\":\"" + plan + "\",\"interval\":\"" + interval + "\"}"));
    }

    /** Hace que el periodo de su suscripción vigente haya terminado hace tres días. */
    private void backdate(User user) {
        jdbc.update("""
                UPDATE subscriptions SET current_period_start = now() - interval '40 days',
                                         current_period_end = now() - interval '3 days',
                                         trial_ends_at = CASE WHEN trial_ends_at IS NULL THEN NULL ELSE now() - interval '3 days' END
                 WHERE user_id = ?::uuid AND status IN ('TRIALING', 'ACTIVE', 'PAST_DUE')""", user.id());
    }

    private int count(User user) {
        return jdbc.queryForObject("SELECT count(*) FROM subscriptions WHERE user_id = ?::uuid", Integer.class, user.id());
    }

    private String statusOf(User user) {
        return jdbc.queryForObject("SELECT status FROM subscriptions WHERE user_id = ?::uuid", String.class, user.id());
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
        return new User(id, token);
    }
}
