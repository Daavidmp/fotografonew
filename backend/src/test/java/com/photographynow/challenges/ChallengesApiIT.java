package com.photographynow.challenges;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.challenges.application.port.out.ChallengeRewardsPort;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.domain.Role;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Recorrido completo de los retos: HTTP → seguridad → casos de uso → PostgreSQL real. El nivel y las recompensas
 * (contexto de progreso) se sustituyen por dobles para controlarlos y comprobar qué se les pide; las fotos son reales.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ChallengesApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @MockitoBean ChallengeLevelPort levels;
    @MockitoBean ChallengeRewardsPort rewards;

    private record User(String id, String token) {
        UUID uuid() {
            return UUID.fromString(id);
        }
    }

    @BeforeEach
    void defaultProgress() {
        when(levels.levelOf(any())).thenReturn(1);
        when(rewards.awardXp(any(), any(), anyInt())).thenAnswer(call -> call.getArgument(2));
    }

    // ------------------------------------------------------------------ ciclo de vida y catálogo

    @Test
    void create_publish_catalog_archive_cycle_and_drafts_stay_hidden() throws Exception {
        User teacher = newUser(Role.INSTRUCTOR);
        User ana = newUser(null);
        String id = create(teacher, "Retrato con ventana", 1, 25,
                "[{\"topicCode\":\"LIGHT\",\"title\":\"Luz lateral\",\"body\":\"Pon al modelo junto a la ventana\"},"
                        + "{\"title\":\"Fondo\",\"body\":\"Despeja el fondo\"}]");

        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(get("/api/challenges?size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]", hasSize(0)));
        mvc.perform(get("/api/admin/challenges?size=100").header("Authorization", bearer(teacher)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].status", contains("DRAFT")));

        mvc.perform(post("/api/admin/challenges/" + id + "/publish").header("Authorization", bearer(teacher))).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/challenges/" + id + "/publish").header("Authorization", bearer(teacher))).andExpect(status().isConflict());

        mvc.perform(get("/api/challenges?size=100").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].locked", contains(false)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].submitted", contains(false)));
        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Retrato con ventana"))
                .andExpect(jsonPath("$.tips", hasSize(2)))
                .andExpect(jsonPath("$.tips[0].title").value("Luz lateral"))
                .andExpect(jsonPath("$.tips[0].topicCode").value("LIGHT"))
                .andExpect(jsonPath("$.tips[1].topicCode").value(nullValue()));

        mvc.perform(put("/api/admin/challenges/" + id).header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Retrato nuevo", 1, 30, "[{\"title\":\"Único\",\"body\":\"Solo este\"}]")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$.title").value("Retrato nuevo")).andExpect(jsonPath("$.tips", hasSize(1)));

        mvc.perform(post("/api/admin/challenges/" + id + "/archive").header("Authorization", bearer(teacher))).andExpect(status().isNoContent());
        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/challenges/" + id + "/archive").header("Authorization", bearer(teacher))).andExpect(status().isConflict());
        mvc.perform(post("/api/admin/challenges/" + UUID.randomUUID() + "/publish").header("Authorization", bearer(teacher)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalid_challenges_are_rejected() throws Exception {
        User teacher = newUser(Role.INSTRUCTOR);

        for (String body : List.of(json("", 1, 10, "[]"), json("T", 0, 10, "[]"), json("T", 1, -5, "[]"),
                json("T", 1, 10, "[{\"topicCode\":\"NO_EXISTE\",\"title\":\"x\",\"body\":\"y\"}]"),
                "{\"description\":\"sin título\",\"category\":\"FREE\"}")) {
            mvc.perform(post("/api/admin/challenges").header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void students_cannot_manage_and_everything_needs_a_token() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Solo staff", 1, 10, "[]"));

        mvc.perform(post("/api/admin/challenges").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content(json("X", 1, 1, "[]"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/challenges/" + id).header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content(json("X", 1, 1, "[]"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/challenges/" + id + "/archive").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/challenges/" + id + "/publish").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/challenges").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/challenges/daily/2030-01-01").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"challengeId\":\"" + id + "\"}")).andExpect(status().isForbidden());

        mvc.perform(get("/api/challenges")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/challenges/daily")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/challenges/submissions/mine")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/challenges/" + id + "/submissions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/challenges")).andExpect(status().isUnauthorized());
    }

    @Test
    void an_admin_can_manage_too() throws Exception {
        User admin = adminUser();

        String id = create(admin, "Del admin", 1, 5, "[]");

        mvc.perform(post("/api/admin/challenges/" + id + "/publish").header("Authorization", bearer(admin))).andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ bloqueo por nivel

    @Test
    void a_challenge_above_my_level_is_locked_and_cannot_be_submitted_until_i_level_up() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Nivel 3", 3, 50, "[]"));
        String photo = insertPhoto(ana);

        mvc.perform(get("/api/challenges?size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].locked", contains(true)));
        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana))).andExpect(jsonPath("$.locked").value(true));
        submit(ana, id, photo).andExpect(status().isForbidden());
        assertThat(count("SELECT count(*) FROM challenge_submissions WHERE challenge_id = ?::uuid", id)).isZero();
        verify(rewards, never()).awardXp(any(), any(), anyInt());

        when(levels.levelOf(ana.uuid())).thenReturn(3);

        mvc.perform(get("/api/challenges/" + id).header("Authorization", bearer(ana))).andExpect(jsonPath("$.locked").value(false));
        submit(ana, id, photo).andExpect(status().isCreated());
    }

    // ------------------------------------------------------------------ envíos

    @Test
    void submitting_with_my_photo_creates_the_submission_asks_for_xp_and_shows_in_mine() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Calle", 1, 40, "[]"));
        String photo = insertPhoto(ana);

        String body = submit(ana, id, photo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.challengeId").value(id))
                .andExpect(jsonPath("$.photoId").value(photo))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.xpAwarded").value(40)).andReturn().getResponse().getContentAsString();
        UUID submissionId = UUID.fromString(JsonPath.read(body, "$.id"));

        verify(rewards, times(1)).awardXp(ana.uuid(), submissionId, 40);
        verify(rewards, times(1)).recordActivity(ana.uuid());
        verify(rewards, never()).awardBadge(any(), any());
        assertThat(jdbc.queryForObject("SELECT xp_awarded FROM challenge_submissions WHERE id = ?::uuid", Integer.class, submissionId.toString()))
                .isEqualTo(40);

        mvc.perform(get("/api/challenges?size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].submitted", contains(true)));
        mvc.perform(get("/api/challenges/submissions/mine").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].challengeTitle").value("Calle"))
                .andExpect(jsonPath("$[0].photoId").value(photo))
                .andExpect(jsonPath("$[0].photoUrl").value(notNullValue()))
                .andExpect(jsonPath("$[0].photoUrlExpiresAt").value(notNullValue()));
        mvc.perform(get("/api/challenges/submissions/mine").header("Authorization", bearer(newUser(null))))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void xp_already_granted_is_stored_as_zero() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Repetido", 1, 40, "[]"));
        when(rewards.awardXp(any(), any(), anyInt())).thenReturn(0);

        submit(ana, id, insertPhoto(ana)).andExpect(status().isCreated()).andExpect(jsonPath("$.xpAwarded").value(0));
    }

    @Test
    void foreign_deleted_and_missing_photos_are_rejected_with_422_and_nothing_is_stored() throws Exception {
        User ana = newUser(null);
        User luis = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Fotos", 1, 10, "[]"));
        String deleted = insertPhoto(ana);
        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?::uuid", deleted);

        for (String photo : List.of(insertPhoto(luis), deleted, UUID.randomUUID().toString())) {
            submit(ana, id, photo).andExpect(status().isUnprocessableContent());
        }
        mvc.perform(post("/api/challenges/" + id + "/submissions").header("Authorization", bearer(ana))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        assertThat(count("SELECT count(*) FROM challenge_submissions WHERE challenge_id = ?::uuid", id)).isZero();
        verify(rewards, never()).awardXp(any(), any(), anyInt());
    }

    @Test
    void submitting_a_draft_or_unknown_challenge_is_a_404() throws Exception {
        User ana = newUser(null);
        String draft = create(newUser(Role.INSTRUCTOR), "Borrador", 1, 10, "[]");

        submit(ana, draft, insertPhoto(ana)).andExpect(status().isNotFound());
        submit(ana, UUID.randomUUID().toString(), insertPhoto(ana)).andExpect(status().isNotFound());
    }

    @Test
    void a_second_submission_is_a_409_and_asks_for_no_more_xp() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Una vez", 1, 40, "[]"));

        submit(ana, id, insertPhoto(ana)).andExpect(status().isCreated());
        submit(ana, id, insertPhoto(ana)).andExpect(status().isConflict());

        assertThat(count("SELECT count(*) FROM challenge_submissions WHERE challenge_id = ?::uuid", id)).isEqualTo(1);
        verify(rewards, times(1)).awardXp(eq(ana.uuid()), any(), eq(40));
    }

    @Test
    void eight_simultaneous_submissions_of_the_same_challenge_let_only_one_win() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Carrera", 1, 40, "[]"));
        List<String> photos = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            photos.add(insertPhoto(ana));
        }

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = new ArrayList<>();
            for (String photo : photos) {
                results.add(pool.submit(() -> {
                    start.await();
                    return submit(ana, id, photo).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
            assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
            assertThat(statuses.stream().filter(s -> s == 409).count()).isEqualTo(7);
        } finally {
            pool.shutdownNow();
        }

        assertThat(count("SELECT count(*) FROM challenge_submissions WHERE challenge_id = ?::uuid", id)).isEqualTo(1);
        verify(rewards, times(1)).awardXp(eq(ana.uuid()), any(), eq(40));
        verify(rewards, times(1)).recordActivity(ana.uuid());
    }

    @Test
    void only_challenges_with_a_light_tip_grant_the_natural_light_badge() throws Exception {
        User ana = newUser(null);
        User teacher = newUser(Role.INSTRUCTOR);
        String plain = publish(create(teacher, "Sin luz", 1, 10, "[{\"topicCode\":\"FRAMING\",\"title\":\"t\",\"body\":\"b\"}]"));
        String light = publish(create(teacher, "Con luz", 1, 10, "[{\"topicCode\":\"LIGHT\",\"title\":\"t\",\"body\":\"b\"}]"));

        submit(ana, plain, insertPhoto(ana)).andExpect(status().isCreated());
        verify(rewards, never()).awardBadge(any(), any());
        submit(ana, light, insertPhoto(ana)).andExpect(status().isCreated());

        verify(rewards, times(1)).awardBadge(ana.uuid(), "NATURAL_LIGHT");
    }

    // ------------------------------------------------------------------ reto del día

    @Test
    void an_explicit_daily_row_wins_and_only_published_challenges_can_be_chosen() throws Exception {
        User ana = newUser(null);
        User teacher = newUser(Role.INSTRUCTOR);
        String chosen = publish(create(teacher, "El del día", 1, 10, "[{\"title\":\"t\",\"body\":\"b\"}]"));
        String draft = create(teacher, "Borrador del día", 1, 10, "[]");
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        mvc.perform(put("/api/admin/challenges/daily/" + today).header("Authorization", bearer(teacher))
                .contentType(MediaType.APPLICATION_JSON).content("{\"challengeId\":\"" + draft + "\"}")).andExpect(status().isNotFound());
        mvc.perform(put("/api/admin/challenges/daily/" + today).header("Authorization", bearer(teacher))
                .contentType(MediaType.APPLICATION_JSON).content("{\"challengeId\":\"" + chosen + "\"}")).andExpect(status().isNoContent());
        mvc.perform(put("/api/admin/challenges/daily/" + today).header("Authorization", bearer(teacher))
                .contentType(MediaType.APPLICATION_JSON).content("{\"challengeId\":\"" + chosen + "\"}")).andExpect(status().isNoContent());   // upsert

        assertThat(count("SELECT count(*) FROM daily_challenges WHERE day = ?::date", today.toString())).isEqualTo(1);
        mvc.perform(get("/api/challenges/daily").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chosen))
                .andExpect(jsonPath("$.tips", hasSize(1)));
    }

    @Test
    void without_a_row_the_daily_challenge_is_deterministic_unlocked_and_writes_nothing() throws Exception {
        User ana = newUser(null);
        publish(create(newUser(Role.INSTRUCTOR), "Candidato", 1, 10, "[]"));
        publish(create(newUser(Role.INSTRUCTOR), "Candidato bloqueado", 99, 10, "[]"));
        jdbc.update("DELETE FROM daily_challenges WHERE day = current_date");   // por si otro test dejó la fila de hoy (UTC)
        jdbc.update("DELETE FROM daily_challenges");

        String first = body(mvc.perform(get("/api/challenges/daily").header("Authorization", bearer(ana))).andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(false)));
        String second = body(mvc.perform(get("/api/challenges/daily").header("Authorization", bearer(ana))).andExpect(status().isOk()));

        assertThat((String) JsonPath.read(first, "$.id")).isEqualTo(JsonPath.read(second, "$.id"));
        assertThat(count("SELECT count(*) FROM daily_challenges")).isZero();
    }

    // ------------------------------------------------------------------ utilidades

    private static String bearer(User user) {
        return "Bearer " + user.token();
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private ResultActions submit(User who, String challengeId, String photoId) throws Exception {
        return mvc.perform(post("/api/challenges/" + challengeId + "/submissions").header("Authorization", bearer(who))
                .contentType(MediaType.APPLICATION_JSON).content("{\"photoId\":\"" + photoId + "\"}"));
    }

    private static String json(String title, int minLevel, int xp, String tips) {
        return "{\"title\":\"" + title + "\",\"description\":\"Descripción del reto\",\"category\":\"PORTRAIT\",\"minLevel\":" + minLevel
                + ",\"xpReward\":" + xp + ",\"estimatedMinutes\":20,\"tips\":" + tips + "}";
    }

    /** Crea un reto (queda en borrador) y devuelve su id. */
    private String create(User staff, String title, int minLevel, int xp, String tips) throws Exception {
        String response = mvc.perform(post("/api/admin/challenges").header("Authorization", bearer(staff))
                        .contentType(MediaType.APPLICATION_JSON).content(json(title, minLevel, xp, tips)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    /** Publica el reto con un administrador y devuelve el mismo id. */
    private String publish(String challengeId) throws Exception {
        mvc.perform(post("/api/admin/challenges/" + challengeId + "/publish").header("Authorization", bearer(adminUser())))
                .andExpect(status().isNoContent());
        return challengeId;
    }

    private long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private String insertPhoto(User owner) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO photos(id, owner_id, storage_key, content_type, size_bytes, width, height) "
                + "VALUES (?, ?::uuid, ?, 'image/png', 1000, 1170, 2532)", id, owner.id(), "photos/" + owner.id() + "/" + id + ".png");
        return id.toString();
    }

    private User adminUser() throws Exception {
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@photographynow.local\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(id, token);
    }

    /** Registra a alguien; el rol (si lo hay) se concede antes de iniciar sesión porque viaja en el token. */
    private User newUser(Role role) throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}")).andExpect(status().isCreated());
        if (role != null) {
            grantRole.grant(new GrantRoleUseCase.Command(email, role));
        }
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(id, token);
    }
}
