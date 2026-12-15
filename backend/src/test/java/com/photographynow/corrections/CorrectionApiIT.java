package com.photographynow.corrections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.domain.Role;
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

/**
 * Recorrido completo de las correcciones: HTTP → seguridad → casos de uso → PostgreSQL real.
 * Las fotos se insertan directamente en la tabla (no hace falta almacén de archivos para estas pruebas).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CorrectionApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;

    private record User(String id, String email, String token) {
    }

    // ------------------------------------------------------------------ pedir

    @Test
    void a_student_requests_a_correction_of_her_own_photo() throws Exception {
        User ana = newUser();
        UUID photo = newPhoto(ana);

        request(ana, photo, "[\"LIGHT\",\"FRAMING\"]", "[{\"x\":62.5,\"y\":40},{\"x\":20,\"y\":70.25}]", "Quiero más cielo")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.studentId").value(ana.id()))
                .andExpect(jsonPath("$.photoId").value(photo.toString()))
                .andExpect(jsonPath("$.correctorId").value(nullValue()))
                .andExpect(jsonPath("$.topics", containsInAnyOrder("FRAMING", "LIGHT")))
                .andExpect(jsonPath("$.marks", hasSize(2)))
                .andExpect(jsonPath("$.marks[0].number").value(1))
                .andExpect(jsonPath("$.marks[0].x").value(62.5))
                .andExpect(jsonPath("$.marks[1].number").value(2))
                .andExpect(jsonPath("$.marks[1].y").value(70.25))
                .andExpect(jsonPath("$.note").value("Quiero más cielo"));
    }

    @Test
    void the_request_is_stored_with_its_topics_and_numbered_marks() throws Exception {
        User ana = newUser();
        String id = idOf(request(ana, newPhoto(ana), "[\"ISO\",\"COLOR\"]", "[{\"x\":10,\"y\":20},{\"x\":30,\"y\":40},{\"x\":50,\"y\":60}]", null)
                .andExpect(status().isCreated()));

        assertThat(jdbc.queryForList("SELECT topic_code FROM correction_topics WHERE correction_id = ?::uuid", String.class, id))
                .containsExactlyInAnyOrder("ISO", "COLOR");
        assertThat(jdbc.queryForList("SELECT number FROM correction_marks WHERE correction_id = ?::uuid ORDER BY number", Integer.class, id))
                .containsExactly(1, 2, 3);
        assertThat(jdbc.queryForObject("SELECT x_percent FROM correction_marks WHERE correction_id = ?::uuid AND number = 2", Double.class, id))
                .isEqualTo(30.0);
    }

    @Test
    void topics_marks_and_note_are_optional() throws Exception {
        User ana = newUser();

        mvc.perform(post("/api/corrections").header("Authorization", "Bearer " + ana.token()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"photoId\":\"" + newPhoto(ana) + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topics", hasSize(0)))
                .andExpect(jsonPath("$.marks", hasSize(0)));
    }

    @Test
    void someone_elses_photo_a_missing_photo_and_a_deleted_photo_are_all_rejected_the_same_way() throws Exception {
        User ana = newUser();
        User luis = newUser();
        UUID lusPhoto = newPhoto(luis);
        UUID deleted = newPhoto(ana);
        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?", deleted);

        request(ana, lusPhoto, "[]", "[]", null).andExpect(status().isUnprocessableContent());
        request(ana, UUID.randomUUID(), "[]", "[]", null).andExpect(status().isUnprocessableContent());
        request(ana, deleted, "[]", "[]", null).andExpect(status().isUnprocessableContent());
    }

    @Test
    void invalid_requests_are_rejected_with_400() throws Exception {
        User ana = newUser();
        UUID photo = newPhoto(ana);

        String fourMarks = "[{\"x\":1,\"y\":1},{\"x\":2,\"y\":2},{\"x\":3,\"y\":3},{\"x\":4,\"y\":4}]";
        request(ana, photo, "[]", fourMarks, null).andExpect(status().isBadRequest());
        request(ana, photo, "[]", "[{\"x\":120,\"y\":10}]", null).andExpect(status().isBadRequest());
        request(ana, photo, "[]", "[{\"x\":10}]", null).andExpect(status().isBadRequest());                 // falta y
        request(ana, photo, "[\"NO_EXISTE\"]", "[]", null).andExpect(status().isBadRequest());               // tema desconocido
        request(ana, photo, "[]", "[]", "x".repeat(501)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/corrections").header("Authorization", "Bearer " + ana.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());                                            // falta photoId
    }

    @Test
    void requesting_needs_a_token() throws Exception {
        mvc.perform(post("/api/corrections").contentType(MediaType.APPLICATION_JSON)
                .content("{\"photoId\":\"" + UUID.randomUUID() + "\"}")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ cupo del plan, premios y avisos

    @Test
    void the_free_plan_allows_one_correction_a_month_and_answers_402_after() throws Exception {
        User ana = newFreeUser();

        request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated());
        request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.quota").value(1))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Premium")));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM corrections WHERE student_id = ?::uuid", Integer.class, ana.id())).isEqualTo(1);
    }

    @Test
    void premium_has_no_limit_and_a_cancelled_request_gives_the_free_slot_back() throws Exception {
        User premium = newUser();
        for (int i = 0; i < 3; i++) {
            request(premium, newPhoto(premium), "[]", "[]", null).andExpect(status().isCreated());
        }

        User ana = newFreeUser();
        String first = JsonPath.read(request(ana, newPhoto(ana), "[]", "[]", null).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/corrections/" + first + "/cancel").header("Authorization", "Bearer " + ana.token())).andExpect(status().isNoContent());

        request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated());
    }

    @Test
    void last_months_requests_do_not_count() throws Exception {
        User ana = newFreeUser();
        String old = JsonPath.read(request(ana, newPhoto(ana), "[]", "[]", null).andReturn().getResponse().getContentAsString(), "$.id");
        jdbc.update("UPDATE corrections SET requested_at = date_trunc('month', now()) - interval '1 day' WHERE id = ?::uuid", old);

        request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated());
    }

    @Test
    void simultaneous_requests_cannot_sneak_past_the_last_free_slot() throws Exception {
        User ana = newFreeUser();
        UUID[] photos = new UUID[6];
        for (int i = 0; i < photos.length; i++) {
            photos[i] = newPhoto(ana);
        }
        ExecutorService pool = Executors.newFixedThreadPool(photos.length);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (UUID photo : photos) {
            results.add(pool.submit(() -> {
                go.await();
                return request(ana, photo, "[]", "[]", null).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> r : results) {
            statuses.add(r.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 402).count()).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM corrections WHERE student_id = ?::uuid", Integer.class, ana.id())).isEqualTo(1);
    }

    @Test
    void accepting_and_completing_notify_the_student_and_delivering_pays_xp_once() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = JsonPath.read(request(ana, newPhoto(ana), "[]", "[]", null).andReturn().getResponse().getContentAsString(), "$.id");

        accept(angel, id).andExpect(status().isOk());
        mvc.perform(post("/api/corrections/" + id + "/complete").header("Authorization", "Bearer " + angel.token())
                .contentType(MediaType.APPLICATION_JSON).content(ADVICE)).andExpect(status().isOk());

        assertThat(jdbc.queryForList("SELECT type FROM notifications WHERE user_id = ?::uuid ORDER BY created_at", String.class, ana.id()))
                .contains("CORRECTION_ACCEPTED", "CORRECTION_READY");
        assertThat(jdbc.queryForObject("SELECT COALESCE(sum(amount), 0) FROM xp_events WHERE user_id = ?::uuid AND source_type = 'CORRECTION' AND source_id = ?::uuid",
                Integer.class, ana.id(), id)).isEqualTo(30);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_badges WHERE user_id = ?::uuid AND badge_code = 'FIRST_PHOTO'", Integer.class, ana.id())).isEqualTo(1);
    }

    // ------------------------------------------------------------------ ver

    @Test
    void the_student_sees_her_correction_with_a_temporary_link_to_the_photo() throws Exception {
        User ana = newUser();
        String id = idOf(request(ana, newPhoto(ana), "[\"FRAMING\"]", "[]", null).andExpect(status().isCreated()));

        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.photo.url").isNotEmpty())
                .andExpect(jsonPath("$.photo.expiresAt").exists());
    }

    @Test
    void a_corrector_can_see_an_open_request_but_a_stranger_student_cannot() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User luis = newUser();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));

        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + angel.token())).andExpect(status().isOk());
        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + luis.token())).andExpect(status().isNotFound());
        mvc.perform(get("/api/corrections/" + UUID.randomUUID()).header("Authorization", "Bearer " + luis.token())).andExpect(status().isNotFound());
    }

    @Test
    void once_taken_other_correctors_lose_sight_of_it_but_admins_keep_it() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User marta = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + angel.token())).andExpect(status().isOk());
        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + marta.token())).andExpect(status().isNotFound());
        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + adminToken())).andExpect(status().isOk());
    }

    @Test
    void the_correction_still_loads_without_a_link_if_the_photo_was_deleted() throws Exception {
        User ana = newUser();
        UUID photo = newPhoto(ana);
        String id = idOf(request(ana, photo, "[]", "[]", null).andExpect(status().isCreated()));
        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?", photo);

        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photo").value(nullValue()));
    }

    // ------------------------------------------------------------------ listados

    @Test
    void mine_lists_only_my_requests_newest_first_with_paging() throws Exception {
        User ana = newUser();
        User luis = newUser();
        String first = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        String second = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        request(luis, newPhoto(luis), "[]", "[]", null).andExpect(status().isCreated());

        mvc.perform(get("/api/corrections/mine").header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[1].id").value(first));
        mvc.perform(get("/api/corrections/mine?size=1&page=1").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(first));
    }

    @Test
    void the_queue_is_for_correctors_only_and_hides_their_own_requests() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String anasRequest = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        String angelsOwn = idOf(request(angel, newPhoto(angel), "[]", "[]", null).andExpect(status().isCreated()));

        mvc.perform(get("/api/corrections/queue").header("Authorization", "Bearer " + angel.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + anasRequest + "')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == '" + angelsOwn + "')]").isEmpty());
        mvc.perform(get("/api/corrections/queue").header("Authorization", "Bearer " + ana.token())).andExpect(status().isForbidden());
        mvc.perform(get("/api/corrections/queue")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ aceptar y cancelar

    @Test
    void a_corrector_takes_a_request_and_it_leaves_the_queue() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));

        accept(angel, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.correctorId").value(angel.id()));

        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo("IN_PROGRESS");
        assertThat(jdbc.queryForObject("SELECT corrector_id::text FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo(angel.id());
        assertThat(jdbc.queryForObject("SELECT accepted_at IS NOT NULL FROM corrections WHERE id = ?::uuid", Boolean.class, id)).isTrue();
        mvc.perform(get("/api/corrections/queue").header("Authorization", "Bearer " + newCorrector().token()))
                .andExpect(jsonPath("$[?(@.id == '" + id + "')]").isEmpty());
    }

    @Test
    void students_cannot_take_requests_and_nobody_takes_their_own() throws Exception {
        User ana = newUser();
        User luis = newUser();
        User angel = newCorrector();
        String anasRequest = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        String angelsOwn = idOf(request(angel, newPhoto(angel), "[]", "[]", null).andExpect(status().isCreated()));

        accept(luis, anasRequest).andExpect(status().isForbidden());          // no es corrector
        accept(angel, angelsOwn).andExpect(status().isForbidden());           // su propia foto
        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, anasRequest)).isEqualTo("REQUESTED");
    }

    @Test
    void a_second_corrector_gets_a_conflict() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User marta = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));

        accept(angel, id).andExpect(status().isOk());
        accept(marta, id).andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("SELECT corrector_id::text FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo(angel.id());
    }

    @Test
    void the_student_cancels_while_open_and_then_nobody_can_take_it() throws Exception {
        User ana = newUser();
        User luis = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));

        cancel(luis, id).andExpect(status().isNotFound());                    // no es suya
        cancel(ana, id).andExpect(status().isNoContent());
        accept(angel, id).andExpect(status().isConflict());
        cancel(ana, id).andExpect(status().isConflict());                     // ya cancelada
        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo("CANCELLED");
    }

    @Test
    void she_cannot_cancel_once_a_corrector_took_it() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        cancel(ana, id).andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ completar

    private static final String ADVICE = "{\"suggestions\":["
            + "{\"title\":\"Mueve el encuadre a la derecha\",\"detail\":\"Así el pico queda en un tercio\",\"x\":38,\"y\":46.5},"
            + "{\"title\":\"Baja un punto la exposición\"}],"
            + "\"crop\":{\"x\":44,\"y\":12,\"width\":50,\"height\":64}}";

    @Test
    void the_corrector_delivers_and_the_student_reads_the_suggestions() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[\"FRAMING\"]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        complete(angel, id, ADVICE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists())
                .andExpect(jsonPath("$.suggestions", hasSize(2)))
                .andExpect(jsonPath("$.suggestions[0].position").value(1))
                .andExpect(jsonPath("$.suggestions[0].title").value("Mueve el encuadre a la derecha"))
                .andExpect(jsonPath("$.suggestions[0].x").value(38.0))
                .andExpect(jsonPath("$.suggestions[1].position").value(2))
                .andExpect(jsonPath("$.suggestions[1].x").value(nullValue()))
                .andExpect(jsonPath("$.crop.width").value(50.0));

        mvc.perform(get("/api/corrections/" + id).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.suggestions", hasSize(2)))
                .andExpect(jsonPath("$.suggestions[1].title").value("Baja un punto la exposición"))
                .andExpect(jsonPath("$.crop.x").value(44.0))
                .andExpect(jsonPath("$.photo.url").isNotEmpty());
        mvc.perform(get("/api/corrections/mine").header("Authorization", "Bearer " + ana.token()))
                .andExpect(jsonPath("$[0].suggestions").value(2))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    @Test
    void the_delivery_is_stored_in_the_tables() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());
        complete(angel, id, ADVICE).andExpect(status().isOk());

        assertThat(jdbc.queryForList("SELECT position FROM correction_suggestions WHERE correction_id = ?::uuid ORDER BY position", Integer.class, id))
                .containsExactly(1, 2);
        assertThat(jdbc.queryForObject("SELECT title FROM correction_suggestions WHERE correction_id = ?::uuid AND position = 1", String.class, id))
                .isEqualTo("Mueve el encuadre a la derecha");
        assertThat(jdbc.queryForObject("SELECT x_percent FROM correction_suggestions WHERE correction_id = ?::uuid AND position = 2", Double.class, id)).isNull();
        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo("COMPLETED");
        assertThat(jdbc.queryForObject("SELECT completed_at IS NOT NULL FROM corrections WHERE id = ?::uuid", Boolean.class, id)).isTrue();
        assertThat(jdbc.queryForObject("SELECT crop_height FROM corrections WHERE id = ?::uuid", Double.class, id)).isEqualTo(64.0);
    }

    @Test
    void the_crop_is_optional() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        complete(angel, id, "{\"suggestions\":[{\"title\":\"Todo bien, solo sube la luz\"}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.crop").value(nullValue()));
        assertThat(jdbc.queryForObject("SELECT crop_x IS NULL FROM corrections WHERE id = ?::uuid", Boolean.class, id)).isTrue();
    }

    @Test
    void invalid_deliveries_are_rejected_and_the_correction_stays_in_progress() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        complete(angel, id, "{\"suggestions\":[]}").andExpect(status().isBadRequest());
        complete(angel, id, "{}").andExpect(status().isBadRequest());
        complete(angel, id, "{\"suggestions\":[{\"title\":\"  \"}]}").andExpect(status().isBadRequest());
        complete(angel, id, "{\"suggestions\":[{\"title\":\"a\",\"x\":10}]}").andExpect(status().isBadRequest());               // x sin y
        complete(angel, id, "{\"suggestions\":[{\"title\":\"a\",\"x\":10,\"y\":120}]}").andExpect(status().isBadRequest());     // fuera de la foto
        complete(angel, id, "{\"suggestions\":[{\"title\":\"a\"}],\"crop\":{\"x\":50,\"y\":0,\"width\":60,\"height\":50}}")
                .andExpect(status().isBadRequest());                                                                             // el recorte se sale
        complete(angel, id, "{\"suggestions\":[{\"title\":\"a\"}],\"crop\":{\"x\":1,\"y\":1}}").andExpect(status().isBadRequest());
        String eleven = "[" + String.join(",", java.util.Collections.nCopies(11, "{\"title\":\"consejo\"}")) + "]";
        complete(angel, id, "{\"suggestions\":" + eleven + "}").andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo("IN_PROGRESS");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correction_suggestions WHERE correction_id = ?::uuid", Integer.class, id)).isZero();
    }

    @Test
    void only_the_corrector_who_holds_it_can_deliver() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User marta = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        complete(ana, id, ADVICE).andExpect(status().isForbidden());                       // la alumna
        complete(marta, id, ADVICE).andExpect(status().isNotFound());                      // otro corrector: ni la ve
        mvc.perform(post("/api/corrections/" + id + "/complete").header("Authorization", "Bearer " + adminToken())
                .contentType(MediaType.APPLICATION_JSON).content(ADVICE)).andExpect(status().isForbidden());   // admin que no la lleva
        mvc.perform(post("/api/corrections/" + id + "/complete").contentType(MediaType.APPLICATION_JSON).content(ADVICE))
                .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id)).isEqualTo("IN_PROGRESS");
    }

    @Test
    void it_cannot_be_delivered_before_being_taken_nor_twice() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));

        complete(angel, id, ADVICE).andExpect(status().isConflict());                      // sin coger

        accept(angel, id).andExpect(status().isOk());
        complete(angel, id, ADVICE).andExpect(status().isOk());
        complete(angel, id, "{\"suggestions\":[{\"title\":\"Otra entrega\"}]}").andExpect(status().isConflict());

        assertThat(jdbc.queryForList("SELECT title FROM correction_suggestions WHERE correction_id = ?::uuid ORDER BY position", String.class, id))
                .containsExactly("Mueve el encuadre a la derecha", "Baja un punto la exposición");   // la primera entrega se conserva
        cancel(ana, id).andExpect(status().isConflict());                                              // ya completada
    }

    @Test
    void when_the_same_delivery_is_sent_many_times_at_once_exactly_one_is_stored() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        accept(angel, id).andExpect(status().isOk());

        int attempts = 6;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 1; i <= attempts; i++) {
            int count = i;   // cada intento trae un número distinto de sugerencias, para saber cuál ganó
            String body = "{\"suggestions\":[" + String.join(",", java.util.Collections.nCopies(count, "{\"title\":\"consejo\"}")) + "]}";
            results.add(pool.submit(() -> {
                go.await();
                return complete(angel, id, body).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses).filteredOn(s -> s == 200).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(attempts - 1);
        // sin duplicados ni mezclas: las posiciones son 1..n sin huecos ni repeticiones
        List<Integer> positions = jdbc.queryForList("SELECT position FROM correction_suggestions WHERE correction_id = ?::uuid ORDER BY position", Integer.class, id);
        assertThat(positions).isNotEmpty().isEqualTo(java.util.stream.IntStream.rangeClosed(1, positions.size()).boxed().toList());
    }

    // ------------------------------------------------------------------ concurrencia real

    @Test
    void only_one_of_several_correctors_who_take_the_same_request_at_once_gets_it() throws Exception {
        User ana = newUser();
        String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
        List<User> correctors = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            correctors.add(newCorrector());
        }

        ExecutorService pool = Executors.newFixedThreadPool(correctors.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (User corrector : correctors) {
            results.add(pool.submit(() -> {
                go.await();
                return accept(corrector, id).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses).filteredOn(s -> s == 200).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(correctors.size() - 1);
        String winner = jdbc.queryForObject("SELECT corrector_id::text FROM corrections WHERE id = ?::uuid", String.class, id);
        assertThat(correctors).extracting(User::id).contains(winner);
    }

    @Test
    void when_a_cancellation_and_an_acceptance_collide_exactly_one_wins_and_the_data_stays_consistent() throws Exception {
        User ana = newUser();
        User angel = newCorrector();

        for (int round = 0; round < 6; round++) {
            String id = idOf(request(ana, newPhoto(ana), "[]", "[]", null).andExpect(status().isCreated()));
            ExecutorService pool = Executors.newFixedThreadPool(2);
            CountDownLatch go = new CountDownLatch(1);
            Future<Integer> accepting = pool.submit(() -> {
                go.await();
                return accept(angel, id).andReturn().getResponse().getStatus();
            });
            Future<Integer> cancelling = pool.submit(() -> {
                go.await();
                return cancel(ana, id).andReturn().getResponse().getStatus();
            });
            go.countDown();
            int acceptStatus = accepting.get(30, TimeUnit.SECONDS);
            int cancelStatus = cancelling.get(30, TimeUnit.SECONDS);
            pool.shutdown();

            String finalStatus = jdbc.queryForObject("SELECT status FROM corrections WHERE id = ?::uuid", String.class, id);
            if (acceptStatus == 200) {
                assertThat(cancelStatus).isEqualTo(409);
                assertThat(finalStatus).isEqualTo("IN_PROGRESS");
            } else {
                assertThat(acceptStatus).isEqualTo(409);
                assertThat(cancelStatus).isEqualTo(204);
                assertThat(finalStatus).isEqualTo("CANCELLED");
            }
        }
    }

    // ------------------------------------------------------------------ utilidades

    private ResultActions request(User user, UUID photo, String topicsJson, String marksJson, String note) throws Exception {
        String noteJson = note == null ? "null" : "\"" + note + "\"";
        return mvc.perform(post("/api/corrections").header("Authorization", "Bearer " + user.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"photoId\":\"" + photo + "\",\"topics\":" + topicsJson + ",\"marks\":" + marksJson + ",\"note\":" + noteJson + "}"));
    }

    private ResultActions accept(User user, String id) throws Exception {
        return mvc.perform(post("/api/corrections/" + id + "/accept").header("Authorization", "Bearer " + user.token()));
    }

    private ResultActions complete(User user, String id, String body) throws Exception {
        return mvc.perform(post("/api/corrections/" + id + "/complete").header("Authorization", "Bearer " + user.token())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions cancel(User user, String id) throws Exception {
        return mvc.perform(post("/api/corrections/" + id + "/cancel").header("Authorization", "Bearer " + user.token()));
    }

    private static String idOf(ResultActions created) throws Exception {
        return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private UUID newPhoto(User owner) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO photos(id, owner_id, storage_key, content_type, size_bytes, width, height) "
                + "VALUES (?, ?::uuid, ?, 'image/jpeg', 1000, 4000, 3000)", id, owner.id(), "photos/" + owner.id() + "/" + id + ".jpg");
        return id;
    }

    /** Una alumna con Premium (sin límite de correcciones): así los tests no chocan con el cupo del plan gratuito. */
    private User newUser() throws Exception {
        User user = newFreeUser();
        makePremium(user);
        return user;
    }

    /** Una alumna con el plan gratuito (1 corrección al mes). */
    private User newFreeUser() throws Exception {
        String email = "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}")).andExpect(status().isCreated());
        return login(email);
    }

    private void makePremium(User user) {
        jdbc.update("INSERT INTO subscriptions(user_id, plan_code, status, billing_interval, current_period_start, current_period_end) "
                + "VALUES (?::uuid, 'PREMIUM', 'ACTIVE', 'MONTH', now() - interval '1 day', now() + interval '30 days')", user.id());
    }

    /** Un usuario con el rol de corrector. El rol se concede antes de iniciar sesión: viaja dentro del token. */
    private User newCorrector() throws Exception {
        String email = "c" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Corrector\"}")).andExpect(status().isCreated());
        grantRole.grant(new GrantRoleUseCase.Command(email, Role.CORRECTOR));
        return login(email);
    }

    private User login(String email) throws Exception {
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new User(id, email, token);
    }

    private String adminToken() throws Exception {
        return JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@photographynow.local\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }
}
