package com.photographynow.references;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.identity.domain.Role;
import com.photographynow.references.application.port.out.ReferenceRewardsPort;
import java.util.List;
import java.util.UUID;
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
 * Recorrido completo de la zona de referencias: HTTP → seguridad → casos de uso → PostgreSQL real. Las recompensas
 * (contexto de progreso) se sustituyen por un doble para comprobar qué se le pide; las fotos son reales.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ReferencesApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @MockitoBean ReferenceRewardsPort rewards;

    private record User(String id, String token) {
        UUID uuid() {
            return UUID.fromString(id);
        }
    }

    @BeforeEach
    void defaultProgress() {
        when(rewards.awardXp(any(), any(), anyInt())).thenAnswer(call -> call.getArgument(2));
    }

    // ------------------------------------------------------------------ ciclo de vida y catálogo

    @Test
    void create_publish_catalog_archive_cycle_and_drafts_stay_hidden() throws Exception {
        User teacher = newUser(Role.INSTRUCTOR);
        User ana = newUser(null);
        String id = create(teacher, "Escena de neón", "FILM", "ADVANCED",
                "[{\"aspect\":\"LIGHT\",\"body\":\"Neones de colores\"},{\"aspect\":\"LENS\",\"body\":\"35 mm\"}]");

        mvc.perform(get("/api/references/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(get("/api/references?size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]", hasSize(0)));
        mvc.perform(get("/api/admin/references?size=100").header("Authorization", bearer(teacher)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].status", contains("DRAFT")));

        mvc.perform(post("/api/admin/references/" + id + "/publish").header("Authorization", bearer(teacher))).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/references/" + id + "/publish").header("Authorization", bearer(teacher))).andExpect(status().isConflict());

        mvc.perform(get("/api/references?size=100").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].favorite", contains(false)));
        mvc.perform(get("/api/references/" + id).header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Escena de neón"))
                .andExpect(jsonPath("$.kind").value("FILM"))
                .andExpect(jsonPath("$.guides", hasSize(2)))
                .andExpect(jsonPath("$.guides[0].aspect").value("LIGHT"))
                .andExpect(jsonPath("$.guides[1].aspect").value("LENS"));

        mvc.perform(put("/api/admin/references/" + id).header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Escena nueva", "FILM", "BEGINNER", "[{\"aspect\":\"COLOR\",\"body\":\"Cian y magenta\"}]")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        mvc.perform(get("/api/references/" + id).header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$.title").value("Escena nueva")).andExpect(jsonPath("$.guides", hasSize(1)))
                .andExpect(jsonPath("$.guides[0].aspect").value("COLOR"));

        mvc.perform(post("/api/admin/references/" + id + "/archive").header("Authorization", bearer(teacher))).andExpect(status().isNoContent());
        mvc.perform(get("/api/references/" + id).header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/references/" + id + "/archive").header("Authorization", bearer(teacher))).andExpect(status().isConflict());
        mvc.perform(post("/api/admin/references/" + UUID.randomUUID() + "/publish").header("Authorization", bearer(teacher)))
                .andExpect(status().isNotFound());
    }

    @Test
    void the_catalog_filters_by_kind_and_difficulty() throws Exception {
        User teacher = newUser(Role.INSTRUCTOR);
        User ana = newUser(null);
        String film = publish(create(teacher, "Filtro película", "FILM", "BEGINNER", "[]"));
        String painting = publish(create(teacher, "Filtro cuadro", "PAINTING", "ADVANCED", "[]"));

        mvc.perform(get("/api/references?kind=PAINTING&size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + painting + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id=='" + film + "')]", hasSize(0)));
        mvc.perform(get("/api/references?difficulty=BEGINNER&size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + film + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id=='" + painting + "')]", hasSize(0)));
        mvc.perform(get("/api/references?kind=FILM&difficulty=ADVANCED&size=100").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$[?(@.id=='" + film + "' || @.id=='" + painting + "')]", hasSize(0)));
    }

    @Test
    void invalid_references_are_rejected() throws Exception {
        User teacher = newUser(Role.INSTRUCTOR);

        for (String body : List.of(json("", "FILM", "BEGINNER", "[]"),
                "{\"title\":\"Sin imagen\",\"kind\":\"FILM\",\"difficulty\":\"BEGINNER\"}",
                json("T", "FILM", "BEGINNER", "[{\"aspect\":\"LIGHT\",\"body\":\"\"}]"),
                json("T", "FILM", "BEGINNER", "[{\"body\":\"sin aspecto\"}]"),
                "{\"title\":\"T\",\"kind\":\"FILM\",\"difficulty\":\"BEGINNER\",\"imageUrl\":\"http://inseguro.test/a.jpg\"}",
                "{\"title\":\"T\",\"kind\":\"FILM\",\"difficulty\":\"BEGINNER\",\"imageUrl\":\"https://x.test/" + "a".repeat(500) + "\"}")) {
            mvc.perform(post("/api/admin/references").header("Authorization", bearer(teacher)).contentType(MediaType.APPLICATION_JSON)
                    .content(body)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void students_cannot_manage_and_everything_needs_a_token() throws Exception {
        User ana = newUser(null);
        String id = publish(create(newUser(Role.INSTRUCTOR), "Solo staff", "FILM", "BEGINNER", "[]"));

        mvc.perform(post("/api/admin/references").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content(json("X", "FILM", "BEGINNER", "[]"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/references/" + id).header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content(json("X", "FILM", "BEGINNER", "[]"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/references/" + id + "/archive").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/references/" + id + "/publish").header("Authorization", bearer(ana))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/references").header("Authorization", bearer(ana))).andExpect(status().isForbidden());

        mvc.perform(get("/api/references")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/references/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/references/favorites")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/references/" + id + "/favorite")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/references/" + id + "/favorite")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/references/attempts/mine")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/references/" + id + "/attempts").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/references")).andExpect(status().isUnauthorized());
    }

    @Test
    void an_admin_can_manage_too() throws Exception {
        User admin = adminUser();

        String id = create(admin, "Del admin", "PHOTOGRAPHER", "INTERMEDIATE", "[]");

        mvc.perform(post("/api/admin/references/" + id + "/publish").header("Authorization", bearer(admin))).andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ favoritos

    @Test
    void favorites_are_idempotent_show_up_in_the_catalog_and_the_list() throws Exception {
        User ana = newUser(null);
        User luis = newUser(null);
        User teacher = newUser(Role.INSTRUCTOR);
        String first = publish(create(teacher, "Favorita uno", "FILM", "BEGINNER", "[]"));
        String second = publish(create(teacher, "Favorita dos", "PAINTING", "BEGINNER", "[]"));

        mvc.perform(put("/api/references/" + first + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        mvc.perform(put("/api/references/" + first + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        mvc.perform(put("/api/references/" + second + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM reference_favorites WHERE user_id = ?::uuid", Long.class, ana.id())).isEqualTo(2);

        mvc.perform(get("/api/references/favorites").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[0].favorite").value(true));
        mvc.perform(get("/api/references/" + first).header("Authorization", bearer(ana))).andExpect(jsonPath("$.favorite").value(true));
        mvc.perform(get("/api/references/" + first).header("Authorization", bearer(luis))).andExpect(jsonPath("$.favorite").value(false));
        mvc.perform(get("/api/references/favorites").header("Authorization", bearer(luis))).andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(delete("/api/references/" + first + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        mvc.perform(delete("/api/references/" + first + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        mvc.perform(delete("/api/references/" + UUID.randomUUID() + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        mvc.perform(get("/api/references/favorites").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(second));
    }

    @Test
    void drafts_and_unknown_references_cannot_be_favorited() throws Exception {
        User ana = newUser(null);
        String draft = create(newUser(Role.INSTRUCTOR), "Borrador favorito", "FILM", "BEGINNER", "[]");

        mvc.perform(put("/api/references/" + draft + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        mvc.perform(put("/api/references/" + UUID.randomUUID() + "/favorite").header("Authorization", bearer(ana))).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM reference_favorites WHERE user_id = ?::uuid", Long.class, ana.id())).isZero();
    }

    // ------------------------------------------------------------------ intentos

    @Test
    void an_attempt_with_my_photo_asks_for_50_xp_and_the_cinephile_badge_for_films_and_shows_in_mine() throws Exception {
        User ana = newUser(null);
        String film = publish(create(newUser(Role.INSTRUCTOR), "Recrear película", "FILM", "BEGINNER", "[]"));
        String photo = insertPhoto(ana);

        String body = attempt(ana, film, photo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceId").value(film))
                .andExpect(jsonPath("$.photoId").value(photo))
                .andExpect(jsonPath("$.xpAwarded").value(50)).andReturn().getResponse().getContentAsString();
        UUID attemptId = UUID.fromString(JsonPath.read(body, "$.id"));

        verify(rewards, times(1)).awardXp(ana.uuid(), attemptId, 50);
        verify(rewards, times(1)).awardBadge(ana.uuid(), "CINEPHILE");
        verify(rewards, times(1)).recordActivity(ana.uuid());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM reference_attempts WHERE user_id = ?::uuid AND reference_id = ?::uuid",
                Long.class, ana.id(), film)).isEqualTo(1);

        mvc.perform(get("/api/references/attempts/mine").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].referenceTitle").value("Recrear película"))
                .andExpect(jsonPath("$[0].photoId").value(photo))
                .andExpect(jsonPath("$[0].photoUrl").value(notNullValue()))
                .andExpect(jsonPath("$[0].photoUrlExpiresAt").value(notNullValue()));
        mvc.perform(get("/api/references/attempts/mine").header("Authorization", bearer(newUser(null))))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void a_reference_that_is_not_a_film_gives_xp_but_no_badge() throws Exception {
        User ana = newUser(null);
        String painting = publish(create(newUser(Role.INSTRUCTOR), "Recrear cuadro", "PAINTING", "BEGINNER", "[]"));

        attempt(ana, painting, insertPhoto(ana)).andExpect(status().isCreated());

        verify(rewards, times(1)).awardXp(any(), any(), anyInt());
        verify(rewards, never()).awardBadge(any(), any());
    }

    @Test
    void foreign_deleted_and_missing_photos_are_rejected_with_422_and_nothing_is_stored() throws Exception {
        User ana = newUser(null);
        User luis = newUser(null);
        String film = publish(create(newUser(Role.INSTRUCTOR), "Fotos ajenas", "FILM", "BEGINNER", "[]"));
        String deleted = insertPhoto(ana);
        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?::uuid", deleted);

        for (String photo : List.of(insertPhoto(luis), deleted, UUID.randomUUID().toString())) {
            attempt(ana, film, photo).andExpect(status().isUnprocessableContent());
        }
        mvc.perform(post("/api/references/" + film + "/attempts").header("Authorization", bearer(ana))
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM reference_attempts WHERE reference_id = ?::uuid", Long.class, film)).isZero();
        verify(rewards, never()).awardXp(any(), any(), anyInt());
    }

    @Test
    void attempting_a_draft_or_unknown_reference_is_a_404() throws Exception {
        User ana = newUser(null);
        String draft = create(newUser(Role.INSTRUCTOR), "Borrador intento", "FILM", "BEGINNER", "[]");

        attempt(ana, draft, insertPhoto(ana)).andExpect(status().isNotFound());
        attempt(ana, UUID.randomUUID().toString(), insertPhoto(ana)).andExpect(status().isNotFound());
        verify(rewards, never()).awardXp(any(), any(), anyInt());
    }

    // ------------------------------------------------------------------ utilidades

    private static String bearer(User user) {
        return "Bearer " + user.token();
    }

    private ResultActions attempt(User who, String referenceId, String photoId) throws Exception {
        return mvc.perform(post("/api/references/" + referenceId + "/attempts").header("Authorization", bearer(who))
                .contentType(MediaType.APPLICATION_JSON).content("{\"photoId\":\"" + photoId + "\"}"));
    }

    private static String json(String title, String kind, String difficulty, String guides) {
        return "{\"title\":\"" + title + "\",\"kind\":\"" + kind + "\",\"description\":\"Descripción\",\"imageUrl\":\"https://img.test/ref.jpg\","
                + "\"difficulty\":\"" + difficulty + "\",\"guides\":" + guides + "}";
    }

    /** Crea una referencia (queda en borrador) y devuelve su id. */
    private String create(User staff, String title, String kind, String difficulty, String guides) throws Exception {
        String response = mvc.perform(post("/api/admin/references").header("Authorization", bearer(staff))
                        .contentType(MediaType.APPLICATION_JSON).content(json(title, kind, difficulty, guides)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    /** Publica la referencia con un administrador y devuelve el mismo id. */
    private String publish(String referenceId) throws Exception {
        mvc.perform(post("/api/admin/references/" + referenceId + "/publish").header("Authorization", bearer(adminUser())))
                .andExpect(status().isNoContent());
        return referenceId;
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
