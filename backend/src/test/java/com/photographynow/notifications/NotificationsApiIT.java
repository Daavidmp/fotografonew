package com.photographynow.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.port.in.NotifyUseCase;
import com.photographynow.notifications.application.port.in.NotifyUseCase.NotificationRequest;
import com.photographynow.notifications.application.port.out.PushGatewayPort;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Bandeja y dispositivos de punta a punta: HTTP → seguridad → casos de uso → PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class NotificationsApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    /** Sustituye al push de log: apunta cada llamada para poder comprobarla. */
    record PushCall(UUID userId, String token, UUID notificationId) {
    }

    static final List<PushCall> PUSHES = new CopyOnWriteArrayList<>();

    @TestConfiguration
    static class RecordingPushConfig {
        @Bean
        @Primary
        PushGatewayPort recordingPush() {
            return (DeviceTokenView device, NotificationView n) -> PUSHES.add(new PushCall(device.userId(), device.token(), n.id()));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired NotifyUseCase notify;
    @Autowired PlatformTransactionManager transactions;

    private record User(String id, String token) {
        UUID uuid() {
            return UUID.fromString(id);
        }
    }

    // ------------------------------------------------------------------ bandeja

    @Test
    void send_and_list_newest_first_with_json_data_round_trip() throws Exception {
        User ana = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "NEW_MESSAGE", "Primera", null, null));
        Thread.sleep(5);
        notify.send(new NotificationRequest(ana.uuid(), "CORRECTION_READY", "¡Corrección lista! 📸",
                "Ñandú, canción y acción: ✨", Map.of("correctionId", "abc-123", "nota", "áéíóú 🎉")));

        mvc.perform(get("/api/notifications").header("Authorization", bearer(ana)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("¡Corrección lista! 📸"))
                .andExpect(jsonPath("$[0].type").value("CORRECTION_READY"))
                .andExpect(jsonPath("$[0].body").value("Ñandú, canción y acción: ✨"))
                .andExpect(jsonPath("$[0].data.correctionId").value("abc-123"))
                .andExpect(jsonPath("$[0].data.nota").value("áéíóú 🎉"))
                .andExpect(jsonPath("$[0].read").value(false))
                .andExpect(jsonPath("$[1].title").value("Primera"))
                .andExpect(jsonPath("$[1].data").isEmpty());
    }

    @Test
    void paging_is_bounded() throws Exception {
        User ana = newUser();
        for (int i = 0; i < 3; i++) {
            notify.send(new NotificationRequest(ana.uuid(), "T", "n" + i, null, null));
        }

        mvc.perform(get("/api/notifications?size=2").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/notifications?size=2&page=1").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/notifications?size=100000").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void unread_only_and_unread_count() throws Exception {
        User ana = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "T", "uno", null, null));
        notify.send(new NotificationRequest(ana.uuid(), "T", "dos", null, null));
        String first = firstId(ana);

        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.count").value(2));

        mvc.perform(post("/api/notifications/" + first + "/read").header("Authorization", bearer(ana)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$.count").value(1));
        mvc.perform(get("/api/notifications?unreadOnly=true").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/notifications").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void mark_read_is_idempotent_and_keeps_the_first_read_date() throws Exception {
        User ana = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "T", "uno", null, null));
        String id = firstId(ana);

        mvc.perform(post("/api/notifications/" + id + "/read").header("Authorization", bearer(ana))).andExpect(status().isNoContent());
        String firstRead = jdbc.queryForObject("SELECT read_at::text FROM notifications WHERE id = ?::uuid", String.class, id);
        mvc.perform(post("/api/notifications/" + id + "/read").header("Authorization", bearer(ana))).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT read_at::text FROM notifications WHERE id = ?::uuid", String.class, id)).isEqualTo(firstRead);
    }

    @Test
    void i_cannot_read_or_mark_other_peoples_notifications() throws Exception {
        User ana = newUser();
        User luis = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "T", "privada", null, null));
        String id = firstId(ana);

        mvc.perform(post("/api/notifications/" + id + "/read").header("Authorization", bearer(luis))).andExpect(status().isNotFound());
        mvc.perform(post("/api/notifications/" + UUID.randomUUID() + "/read").header("Authorization", bearer(luis))).andExpect(status().isNotFound());
        mvc.perform(get("/api/notifications").header("Authorization", bearer(luis))).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(luis))).andExpect(jsonPath("$.count").value(0));
        assertThat(jdbc.queryForObject("SELECT read_at IS NULL FROM notifications WHERE id = ?::uuid", Boolean.class, id)).isTrue();
    }

    @Test
    void read_all_only_marks_mine() throws Exception {
        User ana = newUser();
        User luis = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "T", "a1", null, null));
        notify.send(new NotificationRequest(ana.uuid(), "T", "a2", null, null));
        notify.send(new NotificationRequest(luis.uuid(), "T", "l1", null, null));

        mvc.perform(post("/api/notifications/read-all").header("Authorization", bearer(ana)))
                .andExpect(status().isNoContent()).andExpect(result -> assertThat(result.getResponse().getContentAsString()).isEmpty());

        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(ana))).andExpect(jsonPath("$.count").value(0));
        mvc.perform(get("/api/notifications/unread-count").header("Authorization", bearer(luis))).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void invalid_requests_are_ignored_and_long_texts_are_trimmed() throws Exception {
        User ana = newUser();

        notify.send(new NotificationRequest(null, "T", "sin usuario", null, null));
        notify.send(new NotificationRequest(ana.uuid(), "T", "   ", null, null));
        notify.send(new NotificationRequest(ana.uuid(), "T", null, null, null));
        notify.send(null);
        mvc.perform(get("/api/notifications").header("Authorization", bearer(ana))).andExpect(jsonPath("$", hasSize(0)));

        notify.send(new NotificationRequest(ana.uuid(), "X".repeat(100), "t".repeat(300), null, null));
        mvc.perform(get("/api/notifications").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("t".repeat(120)))
                .andExpect(jsonPath("$[0].type").value("X".repeat(40)));
    }

    // ------------------------------------------------------------------ dispositivos

    @Test
    void register_device_is_idempotent_and_reassigns_to_the_new_owner() throws Exception {
        User ana = newUser();
        User luis = newUser();
        String token = "tok-" + UUID.randomUUID();

        register(ana, "IOS", token).andExpect(status().isOk());
        register(ana, "IOS", token).andExpect(status().isOk());
        assertThat(tokensOf(ana)).isEqualTo(1);

        register(luis, "ANDROID", token).andExpect(status().isOk());   // otra persona inicia sesión en el mismo dispositivo
        assertThat(tokensOf(ana)).isZero();
        assertThat(tokensOf(luis)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE token = ?", Integer.class, token)).isEqualTo(1);
    }

    @Test
    void invalid_devices_are_rejected() throws Exception {
        User ana = newUser();

        register(ana, "IOS", "").andExpect(status().isBadRequest());
        register(ana, "IOS", "x".repeat(4097)).andExpect(status().isBadRequest());
        register(ana, "WINDOWS_PHONE", "tok").andExpect(status().isBadRequest());
        mvc.perform(put("/api/devices").header("Authorization", bearer(ana)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"sin-plataforma\"}")).andExpect(status().isBadRequest());
        register(ana, "WEB", "x".repeat(4096)).andExpect(status().isOk());
        assertThat(tokensOf(ana)).isEqualTo(1);
    }

    @Test
    void a_user_keeps_at_most_20_tokens_and_the_oldest_are_dropped() throws Exception {
        User ana = newUser();
        String prefix = "lim-" + UUID.randomUUID() + "-";
        for (int i = 1; i <= 22; i++) {
            register(ana, "ANDROID", prefix + i).andExpect(status().isOk());
        }

        assertThat(tokensOf(ana)).isEqualTo(20);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE token = ?", Integer.class, prefix + "22")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE token = ?", Integer.class, prefix + "1")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE token = ?", Integer.class, prefix + "2")).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE token = ?", Integer.class, prefix + "3")).isEqualTo(1);
    }

    @Test
    void i_can_only_delete_my_own_token_and_deleting_twice_is_fine() throws Exception {
        User ana = newUser();
        User luis = newUser();
        String token = "del-" + UUID.randomUUID();
        register(ana, "WEB", token).andExpect(status().isOk());

        unregister(luis, token).andExpect(status().isNoContent());
        assertThat(tokensOf(ana)).isEqualTo(1);

        unregister(ana, token).andExpect(status().isNoContent());
        unregister(ana, token).andExpect(status().isNoContent());
        assertThat(tokensOf(ana)).isZero();
    }

    // ------------------------------------------------------------------ seguridad

    @Test
    void everything_needs_a_token() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/notifications/" + UUID.randomUUID() + "/read")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/notifications/read-all")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/devices").contentType(MediaType.APPLICATION_JSON).content("{\"platform\":\"IOS\",\"token\":\"t\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/devices").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"t\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ push

    @Test
    void push_fires_after_commit_for_each_device_of_the_recipient_only() throws Exception {
        User ana = newUser();
        User luis = newUser();
        String t1 = "push-" + UUID.randomUUID();
        String t2 = "push-" + UUID.randomUUID();
        register(ana, "IOS", t1).andExpect(status().isOk());
        register(ana, "WEB", t2).andExpect(status().isOk());
        register(luis, "IOS", "push-" + UUID.randomUUID()).andExpect(status().isOk());

        notify.send(new NotificationRequest(ana.uuid(), "T", "con push", null, null));

        String id = firstId(ana);
        assertThat(PUSHES.stream().filter(p -> p.userId().equals(ana.uuid())).toList())
                .extracting(PushCall::token).containsExactlyInAnyOrder(t1, t2);
        assertThat(PUSHES.stream().filter(p -> p.userId().equals(ana.uuid())).map(PushCall::notificationId))
                .allMatch(n -> n.toString().equals(id));
        assertThat(PUSHES.stream().filter(p -> p.userId().equals(luis.uuid()))).isEmpty();
    }

    @Test
    void no_push_without_devices_and_none_when_the_transaction_rolls_back() throws Exception {
        User ana = newUser();
        notify.send(new NotificationRequest(ana.uuid(), "T", "sin dispositivos", null, null));
        assertThat(PUSHES.stream().filter(p -> p.userId().equals(ana.uuid()))).isEmpty();

        register(ana, "IOS", "rb-" + UUID.randomUUID()).andExpect(status().isOk());
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            notify.send(new NotificationRequest(ana.uuid(), "T", "se deshace", null, null));
            status.setRollbackOnly();
        });

        assertThat(PUSHES.stream().filter(p -> p.userId().equals(ana.uuid()))).isEmpty();
        mvc.perform(get("/api/notifications").header("Authorization", bearer(ana)))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("sin dispositivos"));
    }

    // ------------------------------------------------------------------ utilidades

    private int tokensOf(User user) {
        return jdbc.queryForObject("SELECT count(*) FROM device_tokens WHERE user_id = ?::uuid", Integer.class, user.id());
    }

    private String firstId(User user) throws Exception {
        return JsonPath.read(mvc.perform(get("/api/notifications").header("Authorization", bearer(user)))
                .andReturn().getResponse().getContentAsString(), "$[0].id");
    }

    private ResultActions register(User who, String platform, String token) throws Exception {
        return mvc.perform(put("/api/devices").header("Authorization", bearer(who)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"platform\":\"" + platform + "\",\"token\":\"" + token + "\"}"));
    }

    private ResultActions unregister(User who, String token) throws Exception {
        return mvc.perform(delete("/api/devices").header("Authorization", bearer(who)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    private static String bearer(User user) {
        return "Bearer " + user.token();
    }

    private User newUser() throws Exception {
        String email = "n" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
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
