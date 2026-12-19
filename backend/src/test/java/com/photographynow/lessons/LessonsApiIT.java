package com.photographynow.lessons;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.domain.Role;
import com.photographynow.lessons.application.port.out.LessonAccessPort;
import com.photographynow.lessons.application.port.out.LessonRewardsPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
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
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Recorrido completo de las clases grabadas: HTTP → seguridad → casos de uso → PostgreSQL real.
 * Los puertos hacia planes y progreso se sustituyen por fakes (no dependen de esos contextos).
 * Todas las clases de cada test llevan un título con una marca única, para filtrar el catálogo sin pisarse.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class LessonsApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @Autowired FakeAccess access;
    @Autowired RecordingRewards rewards;

    private record User(String id, String token) {
        UUID uuid() {
            return UUID.fromString(id);
        }
    }

    /** Premium de mentira (quién lo tiene lo decide cada test) y XP/actividad grabados en vez de enviados. */
    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        FakeAccess fakeAccess() {
            return new FakeAccess();
        }

        @Bean
        @Primary
        RecordingRewards recordingRewards() {
            return new RecordingRewards();
        }
    }

    static class FakeAccess implements LessonAccessPort {
        final Set<UUID> premium = ConcurrentHashMap.newKeySet();

        @Override
        public boolean hasPremium(UUID userId) {
            return premium.contains(userId);
        }
    }

    static class RecordingRewards implements LessonRewardsPort {
        record Award(UUID userId, UUID lessonId, int xp) {
        }

        final List<Award> awards = new CopyOnWriteArrayList<>();
        final List<UUID> activity = new CopyOnWriteArrayList<>();

        @Override
        public void lessonCompleted(UUID userId, UUID lessonId, int xp) {
            awards.add(new Award(userId, lessonId, xp));
        }

        @Override
        public void activityToday(UUID userId) {
            activity.add(userId);
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Test
    void create_publish_and_find_it_in_the_catalog() throws Exception {
        User teacher = newInstructor();
        User ana = newStudent();
        String mark = mark();

        String id = createLesson(teacher, mark + " Luz", "BEGINNER", false, "[\"LIGHT\"]", chapters())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.instructorId").value(teacher.id()))
                .andExpect(jsonPath("$.publishedAt").doesNotExist())
                .andExpect(jsonPath("$.chapters", hasSize(2)))
                .andExpect(jsonPath("$.chapters[1].position").value(2))
                .andReturnId();
        assertThat(catalogIds(ana, "q", mark)).isEmpty();

        publish(teacher, id).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());
        String publishedAt = jdbc.queryForObject("SELECT published_at::text FROM lessons WHERE id = ?::uuid", String.class, id);
        publish(teacher, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));   // idempotente
        assertThat(jdbc.queryForObject("SELECT published_at::text FROM lessons WHERE id = ?::uuid", String.class, id)).isEqualTo(publishedAt);

        mvc.perform(get("/api/lessons").param("q", mark).header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].premiumOnly").value(false))
                .andExpect(jsonPath("$[0].locked").value(false))
                .andExpect(jsonPath("$[0].topics[0]").value("LIGHT"))
                .andExpect(jsonPath("$[0].videoUrl").doesNotExist())
                .andExpect(jsonPath("$[0].progress").doesNotExist());
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoUrl").value("https://cdn.example.com/v/video.m3u8"))
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.topics[0]").value("LIGHT"))
                .andExpect(jsonPath("$.chapters", hasSize(2)))
                .andExpect(jsonPath("$.chapters[0].title").value("Intro"));
    }

    @Test
    void a_draft_is_invisible_to_students_and_visible_to_its_author() throws Exception {
        User teacher = newInstructor();
        User ana = newStudent();
        String id = createLesson(teacher, mark() + " Borrador", "BEGINNER", false, "[\"LIGHT\"]", "[]").andReturnId();

        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(put("/api/lessons/" + id + "/progress").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"positionSeconds\":5}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/lessons/" + id + "/complete").header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(put("/api/lessons/" + id + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNotFound());

        mvc.perform(get("/api/instructor/lessons/" + id).header("Authorization", bearer(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        mvc.perform(get("/api/instructor/lessons").header("Authorization", bearer(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id=='" + id + "')]", hasSize(1)));
    }

    @Test
    void roles_and_ownership_are_enforced() throws Exception {
        User teacher = newInstructor();
        User other = newInstructor();
        User admin = register(Role.ADMIN);
        User ana = newStudent();
        String id = createLesson(teacher, mark() + " Mía", "BEGINNER", false, "[\"LIGHT\"]", "[]").andReturnId();

        // una alumna no gestiona: 403
        mvc.perform(post("/api/instructor/lessons").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content(lessonJson("x", "BEGINNER", false, "[\"LIGHT\"]", "[]"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/instructor/lessons").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        publish(ana, id).andExpect(status().isForbidden());

        // otra instructora no ve ni toca la ajena: 404 (no se revela que existe)
        mvc.perform(get("/api/instructor/lessons/" + id).header("Authorization", bearer(other))).andExpect(status().isNotFound());
        update(other, id, lessonJson("Robada", "BEGINNER", false, "[\"LIGHT\"]", "[]")).andExpect(status().isNotFound());
        publish(other, id).andExpect(status().isNotFound());
        archive(other, id).andExpect(status().isNotFound());

        // la administradora sí puede
        update(admin, id, lessonJson("Editada por admin", "ADVANCED", false, "[\"COLOR\"]", "[]"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Editada por admin"))
                .andExpect(jsonPath("$.level").value("ADVANCED")).andExpect(jsonPath("$.topics[0]").value("COLOR"));

        // sin token: 401
        mvc.perform(get("/api/lessons")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/instructor/lessons")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/lessons/" + id + "/complete")).andExpect(status().isUnauthorized());
    }

    @Test
    void publishing_needs_a_topic_and_archiving_removes_it_from_the_catalog() throws Exception {
        User teacher = newInstructor();
        User ana = newStudent();
        String mark = mark();
        String noTopics = createLesson(teacher, mark + " Sin tema", "BEGINNER", false, "[]", "[]").andReturnId();
        publish(teacher, noTopics).andExpect(status().isBadRequest());

        String id = createLesson(teacher, mark + " Archivable", "BEGINNER", false, "[\"LIGHT\"]", "[]").andReturnId();
        publish(teacher, id).andExpect(status().isOk());
        assertThat(catalogIds(ana, "q", mark)).containsExactly(id);

        archive(teacher, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        archive(teacher, id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        assertThat(catalogIds(ana, "q", mark)).isEmpty();
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        update(teacher, id, lessonJson("Nuevo título", "BEGINNER", false, "[\"LIGHT\"]", "[]")).andExpect(status().isConflict());
        publish(teacher, id).andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ catálogo

    @Test
    void the_catalog_filters_by_topic_level_and_text_newest_first() throws Exception {
        User teacher = newInstructor();
        User ana = newStudent();
        String mark = mark();
        String a = createLesson(teacher, mark + " Uno", "BEGINNER", false, "[\"LIGHT\"]", "[]").andReturnId();
        String b = createLesson(teacher, mark + " Dos", "ADVANCED", false, "[\"COLOR\"]", "[]").andReturnId();
        String c = createLesson(teacher, mark + " Retrato_100%", "ADVANCED", false, "[\"LIGHT\",\"COLOR\"]", "[]").andReturnId();
        for (String id : List.of(a, b, c)) {
            publish(teacher, id).andExpect(status().isOk());
        }

        assertThat(catalogIds(ana, "q", mark)).containsExactly(c, b, a);
        assertThat(catalogIds(ana, "q", mark, "topic", "LIGHT")).containsExactly(c, a);
        assertThat(catalogIds(ana, "q", mark, "topic", "light")).containsExactly(c, a);
        assertThat(catalogIds(ana, "q", mark, "level", "ADVANCED")).containsExactly(c, b);
        assertThat(catalogIds(ana, "q", mark, "level", "ADVANCED", "topic", "LIGHT")).containsExactly(c);
        assertThat(catalogIds(ana, "q", mark.toUpperCase() + " dos")).containsExactly(b);   // sin distinguir mayúsculas
        assertThat(catalogIds(ana, "q", mark + " Retrato_100%")).containsExactly(c);
        assertThat(catalogIds(ana, "q", mark + " %")).isEmpty();                              // el % no es comodín
        assertThat(catalogIds(ana, "q", mark, "page", "1", "size", "2")).containsExactly(a);

        mvc.perform(get("/api/lessons").param("level", "EXPERT").header("Authorization", bearer(ana))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/lessons").param("size", "100000").header("Authorization", bearer(ana))).andExpect(status().isOk());
    }

    @Test
    void the_topic_catalog_comes_sorted() throws Exception {
        mvc.perform(get("/api/topics").header("Authorization", bearer(newStudent())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("FRAMING"))
                .andExpect(jsonPath("$[1].code").value("LIGHT"))
                .andExpect(jsonPath("$[0].name").value("Encuadre"));
    }

    // ------------------------------------------------------------------ premium

    @Test
    void a_premium_lesson_is_locked_without_premium_and_open_with_it() throws Exception {
        User teacher = newInstructor();
        User ana = newStudent();
        String mark = mark();
        String id = createLesson(teacher, mark + " Premium", "BEGINNER", true, "[\"LIGHT\"]", chapters()).andReturnId();
        publish(teacher, id).andExpect(status().isOk());

        mvc.perform(get("/api/lessons").param("q", mark).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[0].premiumOnly").value(true)).andExpect(jsonPath("$[0].locked").value(true));
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.premiumOnly").value(true))
                .andExpect(jsonPath("$.videoUrl").doesNotExist())
                .andExpect(jsonPath("$.title").value(mark + " Premium"));
        mvc.perform(put("/api/lessons/" + id + "/progress").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"positionSeconds\":5}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/lessons/" + id + "/complete").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM lesson_progress WHERE lesson_id = ?::uuid", Integer.class, id)).isZero();

        access.premium.add(ana.uuid());
        mvc.perform(get("/api/lessons").param("q", mark).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[0].locked").value(false));
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.videoUrl").value("https://cdn.example.com/v/video.m3u8"));
        mvc.perform(put("/api/lessons/" + id + "/progress").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"positionSeconds\":5}")).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ progreso

    @Test
    void progress_is_an_upsert_capped_at_the_duration() throws Exception {
        String id = publishedLesson();
        User ana = newStudent();

        progress(ana, id, 120).andExpect(status().isOk())
                .andExpect(jsonPath("$.positionSeconds").value(120)).andExpect(jsonPath("$.completed").value(false));
        progress(ana, id, 45).andExpect(status().isOk()).andExpect(jsonPath("$.positionSeconds").value(45));
        progress(ana, id, 99999).andExpect(status().isOk()).andExpect(jsonPath("$.positionSeconds").value(600));
        progress(ana, id, -1).andExpect(status().isBadRequest());
        mvc.perform(put("/api/lessons/" + id + "/progress").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());

        assertThat(rowsOfProgress(id, ana)).isEqualTo(1);
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$.progress.positionSeconds").value(600));
        assertThat(rewards.activity).contains(ana.uuid());
    }

    @Test
    void simultaneous_progress_updates_do_not_fail() throws Exception {
        String id = publishedLesson();
        User ana = newStudent();
        int attempts = 8;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            int position = 10 * (i + 1);
            results.add(pool.submit(() -> {
                go.await();
                return progress(ana, id, position).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        for (Future<Integer> result : results) {
            assertThat(result.get(30, TimeUnit.SECONDS)).isEqualTo(200);
        }
        pool.shutdown();

        assertThat(rowsOfProgress(id, ana)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT position_seconds FROM lesson_progress WHERE lesson_id = ?::uuid AND user_id = ?::uuid",
                Integer.class, id, ana.id())).isBetween(10, 80);
    }

    @Test
    void completing_is_idempotent_and_asks_for_the_xp_once() throws Exception {
        String id = publishedLesson();
        User ana = newStudent();
        progress(ana, id, 30).andExpect(status().isOk());

        mvc.perform(post("/api/lessons/" + id + "/complete").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true)).andExpect(jsonPath("$.positionSeconds").value(30));
        String firstDate = jdbc.queryForObject("SELECT completed_at::text FROM lesson_progress WHERE lesson_id = ?::uuid AND user_id = ?::uuid",
                String.class, id, ana.id());
        mvc.perform(post("/api/lessons/" + id + "/complete").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true));

        assertThat(jdbc.queryForObject("SELECT completed_at::text FROM lesson_progress WHERE lesson_id = ?::uuid AND user_id = ?::uuid",
                String.class, id, ana.id())).isEqualTo(firstDate);
        assertThat(rewards.awards).filteredOn(a -> a.lessonId().equals(UUID.fromString(id)))
                .containsExactly(new RecordingRewards.Award(ana.uuid(), UUID.fromString(id), 100));

        progress(ana, id, 10).andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true));   // no se desmarca
        assertThat(rowsOfProgress(id, ana)).isEqualTo(1);
    }

    @Test
    void completing_without_prior_progress_creates_it() throws Exception {
        String id = publishedLesson();
        User ana = newStudent();

        mvc.perform(post("/api/lessons/" + id + "/complete").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true)).andExpect(jsonPath("$.positionSeconds").value(600));
        assertThat(rowsOfProgress(id, ana)).isEqualTo(1);
    }

    // ------------------------------------------------------------------ favoritas y seguir viendo

    @Test
    void favorites_are_idempotent() throws Exception {
        String id = publishedLesson();
        User ana = newStudent();

        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/api/lessons/" + id + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        }
        mvc.perform(get("/api/lessons/favorites").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].favorite").value(true));
        mvc.perform(get("/api/lessons/" + id).header("Authorization", bearer(ana))).andExpect(jsonPath("$.favorite").value(true));

        for (int i = 0; i < 2; i++) {
            mvc.perform(delete("/api/lessons/" + id + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        }
        mvc.perform(get("/api/lessons/favorites").header("Authorization", bearer(ana))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void completed_lists_only_the_lessons_i_finished() throws Exception {
        String a = publishedLesson();
        String b = publishedLesson();
        String started = publishedLesson();
        User ana = newStudent();
        User luis = newStudent();

        mvc.perform(post("/api/lessons/" + a + "/complete").header("Authorization", bearer(ana))).andExpect(status().isOk());
        mvc.perform(post("/api/lessons/" + b + "/complete").header("Authorization", bearer(ana))).andExpect(status().isOk());
        mvc.perform(put("/api/lessons/" + started + "/progress").header("Authorization", bearer(ana))
                .contentType(MediaType.APPLICATION_JSON).content("{\"positionSeconds\":30}")).andExpect(status().isOk());

        mvc.perform(get("/api/lessons/completed").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.containsInAnyOrder(a, b)))
                .andExpect(jsonPath("$[0].progress.completed").value(true));
        mvc.perform(get("/api/lessons/completed").header("Authorization", bearer(luis))).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void continue_watching_lists_started_unfinished_lessons_last_seen_first() throws Exception {
        String a = publishedLesson();
        String b = publishedLesson();
        String c = publishedLesson();
        String untouched = publishedLesson();
        User ana = newStudent();

        progress(ana, a, 30).andExpect(status().isOk());
        progress(ana, b, 40).andExpect(status().isOk());
        progress(ana, c, 0).andExpect(status().isOk());                       // posición 0: no cuenta como empezada
        progress(ana, a, 50).andExpect(status().isOk());                      // a vuelve a ser la última vista
        mvc.perform(post("/api/lessons/" + b + "/complete").header("Authorization", bearer(ana))).andExpect(status().isOk());   // b ya terminada

        mvc.perform(get("/api/lessons/continue").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(a))
                .andExpect(jsonPath("$[0].progress.positionSeconds").value(50))
                .andExpect(jsonPath("$[0].progress.completed").value(false));
        assertThat(untouched).isNotEqualTo(a);
    }

    // ------------------------------------------------------------------ validación

    @Test
    void invalid_lessons_and_chapters_are_rejected() throws Exception {
        User teacher = newInstructor();
        String ok = "[{\"title\":\"Intro\",\"startSeconds\":0}]";

        createLesson(teacher, "", "BEGINNER", false, "[\"LIGHT\"]", "[]").andExpect(status().isBadRequest());
        createLesson(teacher, "t", "BEGINNER", false, "[\"NOPE\"]", "[]").andExpect(status().isBadRequest());                 // tema que no existe
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]",
                "[{\"title\":\"b\",\"startSeconds\":100},{\"title\":\"a\",\"startSeconds\":50}]").andExpect(status().isBadRequest());   // no crecen
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]",
                "[{\"title\":\"a\",\"startSeconds\":10},{\"title\":\"b\",\"startSeconds\":10}]").andExpect(status().isBadRequest());    // repetido
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]", "[{\"title\":\"a\",\"startSeconds\":600}]").andExpect(status().isBadRequest());   // ≥ duración
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]", "[{\"title\":\" \",\"startSeconds\":0}]").andExpect(status().isBadRequest());
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]", "[{\"title\":\"a\",\"startSeconds\":-5}]").andExpect(status().isBadRequest());
        createLesson(teacher, "t", "BEGINNER", false, "[\"LIGHT\"]", "[{\"title\":\"a\"}]").andExpect(status().isBadRequest());
        createLesson(teacher, "t", "EXPERT", false, "[\"LIGHT\"]", ok).andExpect(status().isBadRequest());
        mvc.perform(post("/api/instructor/lessons").header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                .content(lessonJson("t", "BEGINNER", false, "[\"LIGHT\"]", ok).replace("https://cdn.example.com/v/video.m3u8", "http://cdn.example.com/v.mp4")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/instructor/lessons").header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    void the_chapter_list_is_replaced_as_a_whole() throws Exception {
        User teacher = newInstructor();
        String id = createLesson(teacher, mark() + " Capítulos", "BEGINNER", false, "[\"LIGHT\"]", chapters()).andReturnId();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM lesson_chapters WHERE lesson_id = ?::uuid", Integer.class, id)).isEqualTo(2);

        update(teacher, id, lessonJson("Capítulos", "BEGINNER", false, "[\"LIGHT\",\"COLOR\"]",
                "[{\"title\":\"Solo uno\",\"startSeconds\":30}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapters", hasSize(1)))
                .andExpect(jsonPath("$.chapters[0].position").value(1))
                .andExpect(jsonPath("$.chapters[0].title").value("Solo uno"))
                .andExpect(jsonPath("$.topics", hasSize(2)));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM lesson_chapters WHERE lesson_id = ?::uuid", Integer.class, id)).isEqualTo(1);

        update(teacher, id, lessonJson("Capítulos", "BEGINNER", false, "[\"LIGHT\"]", "[]")).andExpect(status().isOk())
                .andExpect(jsonPath("$.chapters", hasSize(0)));
        // un cuerpo inválido no toca nada
        update(teacher, id, lessonJson("Capítulos", "BEGINNER", false, "[\"LIGHT\"]", "[{\"title\":\"x\",\"startSeconds\":9999}]"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/instructor/lessons/" + id).header("Authorization", bearer(teacher)))
                .andExpect(jsonPath("$.chapters", hasSize(0)));
    }

    @Test
    void a_published_lesson_cannot_lose_all_its_topics() throws Exception {
        User teacher = newInstructor();
        String id = createLesson(teacher, mark() + " Publicada", "BEGINNER", false, "[\"LIGHT\"]", "[]").andReturnId();
        publish(teacher, id).andExpect(status().isOk());

        update(teacher, id, lessonJson("Publicada", "BEGINNER", false, "[]", "[]")).andExpect(status().isBadRequest());
        update(teacher, id, lessonJson("Publicada 2", "BEGINNER", false, "[\"COLOR\"]", "[]"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    // ------------------------------------------------------------------ ayudas

    private static String mark() {
        return "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    private static String bearer(User user) {
        return "Bearer " + user.token();
    }

    private static String chapters() {
        return "[{\"title\":\"Intro\",\"startSeconds\":0},{\"title\":\"Práctica\",\"startSeconds\":120}]";
    }

    private static String lessonJson(String title, String level, boolean premium, String topicsJson, String chaptersJson) {
        return "{\"title\":\"" + title + "\",\"description\":\"Descripción\",\"level\":\"" + level + "\",\"durationSeconds\":600,"
                + "\"videoUrl\":\"https://cdn.example.com/v/video.m3u8\",\"thumbnailUrl\":\"https://cdn.example.com/t/thumb.jpg\","
                + "\"premiumOnly\":" + premium + ",\"topics\":" + topicsJson + ",\"chapters\":" + chaptersJson + "}";
    }

    /** El resultado de una petición, con un atajo para sacar el id de la respuesta. */
    private final class Result {
        private final ResultActions actions;

        Result(ResultActions actions) {
            this.actions = actions;
        }

        Result andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            actions.andExpect(matcher);
            return this;
        }

        String andReturnId() throws Exception {
            return JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.id");
        }
    }

    private Result createLesson(User who, String title, String level, boolean premium, String topicsJson, String chaptersJson) throws Exception {
        return new Result(mvc.perform(post("/api/instructor/lessons").header("Authorization", bearer(who))
                .contentType(MediaType.APPLICATION_JSON).content(lessonJson(title, level, premium, topicsJson, chaptersJson))));
    }

    private ResultActions update(User who, String id, String json) throws Exception {
        return mvc.perform(put("/api/instructor/lessons/" + id).header("Authorization", bearer(who))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions publish(User who, String id) throws Exception {
        return mvc.perform(post("/api/instructor/lessons/" + id + "/publish").header("Authorization", bearer(who)));
    }

    private ResultActions archive(User who, String id) throws Exception {
        return mvc.perform(post("/api/instructor/lessons/" + id + "/archive").header("Authorization", bearer(who)));
    }

    private ResultActions progress(User who, String id, int position) throws Exception {
        return mvc.perform(put("/api/lessons/" + id + "/progress").header("Authorization", bearer(who))
                .contentType(MediaType.APPLICATION_JSON).content("{\"positionSeconds\":" + position + "}"));
    }

    /** Una clase publicada y gratuita, de una instructora nueva. */
    private String publishedLesson() throws Exception {
        User teacher = newInstructor();
        String id = createLesson(teacher, mark() + " Gratis", "BEGINNER", false, "[\"LIGHT\"]", chapters()).andReturnId();
        publish(teacher, id).andExpect(status().isOk());
        return id;
    }

    private int rowsOfProgress(String lessonId, User who) {
        return jdbc.queryForObject("SELECT count(*) FROM lesson_progress WHERE lesson_id = ?::uuid AND user_id = ?::uuid",
                Integer.class, lessonId, who.id());
    }

    /** Ids del catálogo, en el orden devuelto. {@code params} son pares nombre, valor. */
    private List<String> catalogIds(User who, String... params) throws Exception {
        var request = get("/api/lessons").header("Authorization", bearer(who));
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        String body = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(body, "$[*].id");
        return ids;
    }

    private User newStudent() throws Exception {
        return register(null);
    }

    private User newInstructor() throws Exception {
        return register(Role.INSTRUCTOR);
    }

    private User register(Role role) throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}")).andExpect(status().isCreated());
        if (role != null) {
            grantRole.grant(new GrantRoleUseCase.Command(email, role));   // antes de iniciar sesión: el rol viaja en el token
        }
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(id, token);
    }
}
