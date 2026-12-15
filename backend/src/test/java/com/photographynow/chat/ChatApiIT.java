package com.photographynow.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Recorrido completo del chat: se pide una corrección, un corrector la acepta (eso abre la conversación) y
 * se conversa. HTTP → seguridad → casos de uso → PostgreSQL real.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)   // servidor real: los WebSocket lo necesitan
@AutoConfigureMockMvc
@Testcontainers
class ChatApiIT {

    private static final String PASSWORD = "clave-segura-1";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @LocalServerPort int port;

    private record User(String id, String token) {
    }

    /** Una alumna, su corrector y la conversación que se abre cuando él acepta su corrección. */
    private record Chat(User ana, User angel, String correctionId, String conversationId) {
    }

    // ------------------------------------------------------------------ apertura

    @Test
    void accepting_a_correction_opens_a_conversation_for_both_people() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String correction = requestAndPhoto(ana);

        mvc.perform(get("/api/conversations/by-correction/" + correction).header("Authorization", "Bearer " + ana.token()))
                .andExpect(status().isNotFound());   // todavía nadie la ha cogido

        accept(angel, correction);

        for (User who : List.of(ana, angel)) {
            mvc.perform(get("/api/conversations/by-correction/" + correction).header("Authorization", "Bearer " + who.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.correctionId").value(correction))
                    .andExpect(jsonPath("$.participants", containsInAnyOrder(ana.id(), angel.id())));
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversations WHERE correction_id = ?::uuid", Integer.class, correction)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversation_participants cp JOIN conversations c ON c.id = cp.conversation_id "
                + "WHERE c.correction_id = ?::uuid", Integer.class, correction)).isEqualTo(2);
    }

    @Test
    void a_stranger_cannot_find_the_conversation_and_it_needs_a_token() throws Exception {
        Chat chat = openChat();
        User luis = newUser();
        User marta = newCorrector();

        for (User stranger : List.of(luis, marta)) {
            mvc.perform(get("/api/conversations/by-correction/" + chat.correctionId()).header("Authorization", "Bearer " + stranger.token()))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/conversations/by-correction/" + chat.correctionId())).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ conversar

    @Test
    void both_people_write_and_read_newest_first() throws Exception {
        Chat chat = openChat();

        send(chat.ana(), chat, "  Esta foto no vale nada…  ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("Esta foto no vale nada…"))
                .andExpect(jsonPath("$.senderId").value(chat.ana().id()))
                .andExpect(jsonPath("$.conversationId").value(chat.conversationId()));
        send(chat.angel(), chat, "Mueve el encuadre a la derecha").andExpect(status().isCreated());
        send(chat.ana(), chat, "¿Encuadre? ¿Qué es eso?").andExpect(status().isCreated());

        for (User who : List.of(chat.ana(), chat.angel())) {
            mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + who.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)))
                    .andExpect(jsonPath("$[0].body").value("¿Encuadre? ¿Qué es eso?"))
                    .andExpect(jsonPath("$[0].senderId").value(chat.ana().id()))
                    .andExpect(jsonPath("$[1].senderId").value(chat.angel().id()))
                    .andExpect(jsonPath("$[2].body").value("Esta foto no vale nada…"));
        }
        assertThat(jdbc.queryForList("SELECT DISTINCT kind FROM messages WHERE conversation_id = ?::uuid", String.class, chat.conversationId()))
                .containsExactly("TEXT");
    }

    @Test
    void invalid_messages_are_rejected() throws Exception {
        Chat chat = openChat();

        send(chat.ana(), chat, "   ").andExpect(status().isBadRequest());
        send(chat.ana(), chat, "x".repeat(2001)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + chat.ana().token())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM messages WHERE conversation_id = ?::uuid", Integer.class, chat.conversationId())).isZero();
    }

    @Test
    void people_outside_the_conversation_cannot_read_write_or_mark_it_read() throws Exception {
        Chat chat = openChat();
        send(chat.ana(), chat, "privado").andExpect(status().isCreated());
        User luis = newUser();
        User marta = newCorrector();

        for (User stranger : List.of(luis, marta)) {
            mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + stranger.token()))
                    .andExpect(status().isNotFound());
            send(stranger, chat, "intruso").andExpect(status().isNotFound());
            mvc.perform(post("/api/conversations/" + chat.conversationId() + "/read").header("Authorization", "Bearer " + stranger.token()))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/conversations/" + UUID.randomUUID() + "/messages").header("Authorization", "Bearer " + chat.ana().token()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages")).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM messages WHERE conversation_id = ?::uuid", Integer.class, chat.conversationId())).isEqualTo(1);
    }

    @Test
    void the_cursor_pages_backwards_without_repeating_or_skipping() throws Exception {
        Chat chat = openChat();
        for (int i = 1; i <= 7; i++) {
            send(i % 2 == 0 ? chat.angel() : chat.ana(), chat, "mensaje " + i).andExpect(status().isCreated());
        }

        List<String> bodies = new ArrayList<>();
        String before = null;
        for (int page = 0; page < 5; page++) {
            String url = "/api/conversations/" + chat.conversationId() + "/messages?size=3" + (before == null ? "" : "&before=" + before);
            String json = mvc.perform(get(url).header("Authorization", "Bearer " + chat.ana().token()))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            List<String> pageBodies = JsonPath.read(json, "$[*].body");
            if (pageBodies.isEmpty()) {
                break;
            }
            bodies.addAll(pageBodies);
            before = JsonPath.read(json, "$[" + (pageBodies.size() - 1) + "].id");
        }

        assertThat(bodies).containsExactly("mensaje 7", "mensaje 6", "mensaje 5", "mensaje 4", "mensaje 3", "mensaje 2", "mensaje 1");
    }

    @Test
    void a_cursor_taken_from_another_conversation_reveals_nothing() throws Exception {
        Chat mine = openChat();
        Chat other = openChat();
        send(other.ana(), other, "secreto de otra conversación").andExpect(status().isCreated());
        String foreignMessage = JsonPath.read(mvc.perform(get("/api/conversations/" + other.conversationId() + "/messages")
                .header("Authorization", "Bearer " + other.ana().token())).andReturn().getResponse().getContentAsString(), "$[0].id");
        send(mine.ana(), mine, "mío").andExpect(status().isCreated());

        mvc.perform(get("/api/conversations/" + mine.conversationId() + "/messages?before=" + foreignMessage)
                        .header("Authorization", "Bearer " + mine.ana().token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // ------------------------------------------------------------------ lista y no leídos

    @Test
    void the_chat_list_shows_the_last_message_and_how_many_are_unread_until_marked_as_read() throws Exception {
        Chat chat = openChat();
        send(chat.ana(), chat, "Esta foto no vale nada…").andExpect(status().isCreated());
        send(chat.angel(), chat, "Mueve el encuadre a la derecha").andExpect(status().isCreated());
        send(chat.angel(), chat, "Te paso una clase").andExpect(status().isCreated());

        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + chat.ana().token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(chat.conversationId()))
                .andExpect(jsonPath("$[0].unread").value(2))
                .andExpect(jsonPath("$[0].lastMessage.body").value("Te paso una clase"))
                .andExpect(jsonPath("$[0].participants", hasSize(2)));
        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(jsonPath("$[0].unread").value(0));        // Ángel contestó el último: está al día

        mvc.perform(post("/api/conversations/" + chat.conversationId() + "/read").header("Authorization", "Bearer " + chat.ana().token()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + chat.ana().token()))
                .andExpect(jsonPath("$[0].unread").value(0));
    }

    @Test
    void the_list_only_has_my_conversations_most_recent_activity_first() throws Exception {
        Chat older = openChat();
        send(older.ana(), older, "primera").andExpect(status().isCreated());
        // la misma alumna abre otra corrección con otro corrector
        User marta = newCorrector();
        String secondCorrection = requestAndPhoto(older.ana());
        accept(marta, secondCorrection);
        String newerConversation = JsonPath.read(mvc.perform(get("/api/conversations/by-correction/" + secondCorrection)
                .header("Authorization", "Bearer " + older.ana().token())).andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/api/conversations/" + newerConversation + "/messages").header("Authorization", "Bearer " + marta.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"segunda\"}")).andExpect(status().isCreated());

        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + older.ana().token()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(newerConversation))
                .andExpect(jsonPath("$[0].lastMessage.body").value("segunda"))
                .andExpect(jsonPath("$[1].id").value(older.conversationId()));
        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + newUser().token()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void a_conversation_with_no_messages_shows_up_without_a_last_message() throws Exception {
        Chat chat = openChat();

        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(jsonPath("$[0].id").value(chat.conversationId()))
                .andExpect(jsonPath("$[0].lastMessage").value(nullValue()))
                .andExpect(jsonPath("$[0].unread").value(0));
    }

    @Test
    void writing_marks_what_the_sender_had_read_in_the_database() throws Exception {
        Chat chat = openChat();
        assertThat(lastReadOf(chat, chat.ana())).isNull();

        send(chat.ana(), chat, "hola").andExpect(status().isCreated());

        assertThat(lastReadOf(chat, chat.ana())).isNotNull();
        assertThat(lastReadOf(chat, chat.angel())).isNull();
    }

    // ------------------------------------------------------------------ ciclo de vida y concurrencia

    @Test
    void the_chat_keeps_working_after_the_correction_is_completed() throws Exception {
        Chat chat = openChat();
        mvc.perform(post("/api/corrections/" + chat.correctionId() + "/complete").header("Authorization", "Bearer " + chat.angel().token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"suggestions\":[{\"title\":\"Endereza el horizonte\"}]}")).andExpect(status().isOk());

        send(chat.ana(), chat, "Gracias, ahora lo entiendo").andExpect(status().isCreated());
        send(chat.angel(), chat, "¡De nada!").andExpect(status().isCreated());
    }

    @Test
    void many_messages_sent_at_once_are_all_stored_and_come_back_in_a_consistent_order() throws Exception {
        Chat chat = openChat();
        int total = 12;
        ExecutorService pool = Executors.newFixedThreadPool(total);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            User sender = i % 2 == 0 ? chat.ana() : chat.angel();
            String text = "mensaje simultáneo " + i;
            results.add(pool.submit(() -> {
                go.await();
                return send(sender, chat, text).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        for (Future<Integer> result : results) {
            assertThat(result.get(30, TimeUnit.SECONDS)).isEqualTo(201);
        }
        pool.shutdown();

        String json = mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages?size=50")
                .header("Authorization", "Bearer " + chat.ana().token())).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(json, "$[*].id");
        List<String> times = JsonPath.read(json, "$[*].createdAt");
        assertThat(ids).hasSize(total).doesNotHaveDuplicates();
        assertThat(new HashSet<>(JsonPath.<List<String>>read(json, "$[*].body"))).hasSize(total);
        assertThat(times).isSortedAccordingTo(java.util.Comparator.reverseOrder());   // del más reciente al más antiguo
    }

    // ------------------------------------------------------------------ chat directo, sin corrección

    @Test
    void a_student_opens_a_chat_with_a_corrector_whenever_she_wants_without_any_correction() throws Exception {
        User ana = newUser();
        User angel = newCorrector();

        String conversation = idOf(openDirect(ana, angel.id()).andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("DIRECT"))
                .andExpect(jsonPath("$.correctionId").value(nullValue()))
                .andExpect(jsonPath("$.participants", containsInAnyOrder(ana.id(), angel.id()))));

        writeTo(ana, conversation, "Hola, ¿podrías ayudarme con el encuadre?").andExpect(status().isCreated());
        writeTo(angel, conversation, "¡Claro, cuéntame!").andExpect(status().isCreated());

        for (User who : List.of(ana, angel)) {
            mvc.perform(get("/api/conversations/" + conversation + "/messages").header("Authorization", "Bearer " + who.token()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].body").value("¡Claro, cuéntame!"));
        }
        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + angel.token()))
                .andExpect(jsonPath("$[0].id").value(conversation))
                .andExpect(jsonPath("$[0].kind").value("DIRECT"))
                .andExpect(jsonPath("$[0].unread").value(0));
    }

    @Test
    void opening_it_again_returns_the_same_chat_whoever_opens_it_and_stores_only_one() throws Exception {
        User ana = newUser();
        User angel = newCorrector();

        String first = idOf(openDirect(ana, angel.id()).andExpect(status().isOk()));
        String again = idOf(openDirect(ana, angel.id()).andExpect(status().isOk()));
        String fromTheOtherSide = idOf(openDirect(angel, ana.id()).andExpect(status().isOk()));

        assertThat(again).isEqualTo(first);
        assertThat(fromTheOtherSide).isEqualTo(first);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversations WHERE kind = 'DIRECT' AND id IN "
                + "(SELECT conversation_id FROM conversation_participants WHERE user_id = ?::uuid)", Integer.class, ana.id())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversation_participants WHERE conversation_id = ?::uuid", Integer.class, first)).isEqualTo(2);
    }

    @Test
    void two_students_cannot_open_a_chat_but_an_admin_counts_as_staff() throws Exception {
        User ana = newUser();
        User luis = newUser();
        String adminId = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + adminToken()))
                .andReturn().getResponse().getContentAsString(), "$.id");

        openDirect(ana, luis.id()).andExpect(status().isForbidden());
        openDirect(ana, adminId).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversation_participants WHERE user_id = ?::uuid", Integer.class, luis.id())).isZero();
    }

    @Test
    void invalid_requests_to_open_a_direct_chat() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User suspended = newCorrector();
        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE id = ?::uuid", suspended.id());

        openDirect(ana, ana.id()).andExpect(status().isBadRequest());                                    // consigo misma
        openDirect(ana, UUID.randomUUID().toString()).andExpect(status().isNotFound());                  // no existe
        openDirect(ana, suspended.id()).andExpect(status().isNotFound());                                // cuenta suspendida
        mvc.perform(post("/api/conversations").header("Authorization", "Bearer " + ana.token())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/conversations").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"" + angel.id() + "\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void a_direct_chat_is_private_to_its_two_people() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        User luis = newUser();
        User marta = newCorrector();
        String conversation = idOf(openDirect(ana, angel.id()).andExpect(status().isOk()));
        writeTo(ana, conversation, "privado").andExpect(status().isCreated());

        for (User stranger : List.of(luis, marta)) {
            mvc.perform(get("/api/conversations/" + conversation + "/messages").header("Authorization", "Bearer " + stranger.token()))
                    .andExpect(status().isNotFound());
            writeTo(stranger, conversation, "intruso").andExpect(status().isNotFound());
        }
    }

    @Test
    void a_direct_chat_and_the_chat_of_a_correction_between_the_same_two_people_are_separate() throws Exception {
        Chat correctionChat = openChat();

        String direct = idOf(openDirect(correctionChat.ana(), correctionChat.angel().id()).andExpect(status().isOk()));

        assertThat(direct).isNotEqualTo(correctionChat.conversationId());
        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + correctionChat.ana().token()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.kind == 'DIRECT')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.kind == 'CORRECTION')]", hasSize(1)));
    }

    @Test
    void when_both_people_open_the_chat_at_the_same_time_exactly_one_conversation_exists() throws Exception {
        User ana = newUser();
        User angel = newCorrector();

        int attempts = 8;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            boolean anaOpens = i % 2 == 0;
            results.add(pool.submit(() -> {
                go.await();
                ResultActions opened = anaOpens ? openDirect(ana, angel.id()) : openDirect(angel, ana.id());
                assertThat(opened.andReturn().getResponse().getStatus()).isEqualTo(200);   // nadie recibe un error por la carrera
                return JsonPath.read(opened.andReturn().getResponse().getContentAsString(), "$.id");
            }));
        }
        go.countDown();
        Set<String> ids = new HashSet<>();
        for (Future<String> result : results) {
            ids.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(ids).hasSize(1);                                          // todos recibieron la misma conversación
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversations WHERE direct_key = ?", Integer.class,
                jdbc.queryForObject("SELECT direct_key FROM conversations WHERE id = ?::uuid", String.class, ids.iterator().next()))).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversation_participants WHERE conversation_id = ?::uuid", Integer.class,
                ids.iterator().next())).isEqualTo(2);                         // sin participantes duplicados ni conversaciones huérfanas
    }

    // ------------------------------------------------------------------ emojis

    @Test
    void emojis_survive_the_whole_trip_including_the_database() throws Exception {
        Chat chat = openChat();
        String text = "Gracias 👍🏽 por la ayuda 👨‍👩‍👧‍👦 desde 🇪🇸 ❤️";

        send(chat.ana(), chat, text).andExpect(status().isCreated()).andExpect(jsonPath("$.body").value(text));

        mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(jsonPath("$[0].body").value(text));
        assertThat(jdbc.queryForObject("SELECT body FROM messages WHERE conversation_id = ?::uuid", String.class, chat.conversationId())).isEqualTo(text);
    }

    @Test
    void the_limit_counts_real_characters_so_two_thousand_emojis_fit_and_two_thousand_and_one_do_not() throws Exception {
        Chat chat = openChat();

        send(chat.ana(), chat, "😀".repeat(2000)).andExpect(status().isCreated());
        send(chat.ana(), chat, "😀".repeat(2001)).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ capturas y fotos adjuntas

    @Test
    void a_screenshot_is_sent_as_a_photo_message_and_the_other_person_can_see_it() throws Exception {
        Chat chat = openChat();
        String screenshot = insertPhoto(chat.ana());

        sendPhoto(chat.ana(), chat, screenshot, "Así me sale en pantalla")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("IMAGE"))
                .andExpect(jsonPath("$.body").value("Así me sale en pantalla"))
                .andExpect(jsonPath("$.photo.id").value(screenshot))
                .andExpect(jsonPath("$.photo.url").isNotEmpty());

        mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].kind").value("IMAGE"))
                .andExpect(jsonPath("$[0].senderId").value(chat.ana().id()))
                .andExpect(jsonPath("$[0].photo.url").isNotEmpty())
                .andExpect(jsonPath("$[0].photo.expiresAt").exists());
        assertThat(jdbc.queryForObject("SELECT kind FROM messages WHERE conversation_id = ?::uuid", String.class, chat.conversationId())).isEqualTo("IMAGE");
        assertThat(jdbc.queryForObject("SELECT photo_id::text FROM messages WHERE conversation_id = ?::uuid", String.class, chat.conversationId())).isEqualTo(screenshot);
    }

    @Test
    void the_caption_is_optional_and_a_text_message_still_works_in_the_same_endpoint() throws Exception {
        Chat chat = openChat();

        sendPhoto(chat.ana(), chat, insertPhoto(chat.ana()), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value(nullValue()))
                .andExpect(jsonPath("$.photo.url").isNotEmpty());
        send(chat.angel(), chat, "Recibida, la miro ahora").andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("TEXT"))
                .andExpect(jsonPath("$.photo").value(nullValue()));
    }

    @Test
    void you_cannot_attach_someone_elses_photo_or_one_that_does_not_exist() throws Exception {
        Chat chat = openChat();
        String angelsPhoto = insertPhoto(chat.angel());
        String deleted = insertPhoto(chat.ana());
        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?::uuid", deleted);

        sendPhoto(chat.ana(), chat, angelsPhoto, null).andExpect(status().isUnprocessableContent());
        sendPhoto(chat.ana(), chat, UUID.randomUUID().toString(), null).andExpect(status().isUnprocessableContent());
        sendPhoto(chat.ana(), chat, deleted, null).andExpect(status().isUnprocessableContent());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM messages WHERE conversation_id = ?::uuid", Integer.class, chat.conversationId())).isZero();
    }

    @Test
    void a_stranger_cannot_send_photos_into_the_conversation() throws Exception {
        Chat chat = openChat();
        User luis = newUser();

        sendPhoto(luis, chat, insertPhoto(luis), "intruso").andExpect(status().isNotFound());
    }

    @Test
    void an_empty_request_is_rejected_and_a_too_long_caption_too() throws Exception {
        Chat chat = openChat();

        mvc.perform(post("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + chat.ana().token())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        sendPhoto(chat.ana(), chat, insertPhoto(chat.ana()), "x".repeat(2001)).andExpect(status().isBadRequest());
    }

    @Test
    void if_the_sender_deletes_the_photo_the_message_stays_without_the_picture() throws Exception {
        Chat chat = openChat();
        String screenshot = insertPhoto(chat.ana());
        sendPhoto(chat.ana(), chat, screenshot, "captura").andExpect(status().isCreated());

        jdbc.update("UPDATE photos SET deleted_at = now() WHERE id = ?::uuid", screenshot);

        mvc.perform(get("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].body").value("captura"))
                .andExpect(jsonPath("$[0].photo").value(nullValue()));
    }

    @Test
    void the_chat_list_shows_that_the_last_message_is_a_photo() throws Exception {
        Chat chat = openChat();
        sendPhoto(chat.ana(), chat, insertPhoto(chat.ana()), null).andExpect(status().isCreated());

        mvc.perform(get("/api/conversations").header("Authorization", "Bearer " + chat.angel().token()))
                .andExpect(jsonPath("$[0].lastMessage.kind").value("IMAGE"))
                .andExpect(jsonPath("$[0].lastMessage.body").value(nullValue()))
                .andExpect(jsonPath("$[0].unread").value(1));
    }

    // ------------------------------------------------------------------ tiempo real (WebSocket)

    /** Un cliente WebSocket que apunta lo que recibe. */
    private final class Listener extends TextWebSocketHandler implements AutoCloseable {
        final BlockingQueue<String> received = new LinkedBlockingQueue<>();
        final CompletableFuture<CloseStatus> closed = new CompletableFuture<>();
        WebSocketSession session;

        Listener(String bearer) throws Exception {
            this(bearer, false);
        }

        /** {@code asSubprotocol}: como lo hace un navegador, que no puede poner la cabecera Authorization. */
        Listener(String bearer, boolean asSubprotocol) throws Exception {
            WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
            if (bearer != null && asSubprotocol) {
                headers.setSecWebSocketProtocol(List.of("bearer", bearer));
            } else if (bearer != null) {
                headers.add("Authorization", "Bearer " + bearer);
            }
            session = new StandardWebSocketClient().execute(this, headers, URI.create("ws://localhost:" + port + "/ws/chat"))
                    .get(10, TimeUnit.SECONDS);
        }

        @Override
        protected void handleTextMessage(WebSocketSession s, TextMessage message) {
            received.add(message.getPayload());
        }

        @Override
        public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
            closed.complete(status);
        }

        String next() throws InterruptedException {
            return received.poll(5, TimeUnit.SECONDS);
        }

        boolean silentFor500ms() throws InterruptedException {
            return received.poll(500, TimeUnit.MILLISECONDS) == null;
        }

        @Override
        public void close() throws Exception {
            session.close();
        }
    }

    @Test
    void a_text_message_reaches_the_other_persons_open_socket_instantly() throws Exception {
        Chat chat = openChat();
        try (Listener angel = new Listener(chat.angel().token())) {
            send(chat.ana(), chat, "¿Lo ves ahora? 👀").andExpect(status().isCreated());

            String event = angel.next();
            assertThat(event).isNotNull();
            assertThat((String) JsonPath.read(event, "$.type")).isEqualTo("message.created");
            assertThat((String) JsonPath.read(event, "$.conversationId")).isEqualTo(chat.conversationId());
            assertThat((String) JsonPath.read(event, "$.message.body")).isEqualTo("¿Lo ves ahora? 👀");
            assertThat((String) JsonPath.read(event, "$.message.senderId")).isEqualTo(chat.ana().id());
            assertThat((String) JsonPath.read(event, "$.message.kind")).isEqualTo("TEXT");
        }
    }

    @Test
    void the_sender_other_devices_are_notified_too() throws Exception {
        Chat chat = openChat();
        try (Listener phone = new Listener(chat.ana().token()); Listener tablet = new Listener(chat.ana().token())) {
            send(chat.ana(), chat, "desde el móvil").andExpect(status().isCreated());

            assertThat(phone.next()).contains("desde el móvil");
            assertThat(tablet.next()).contains("desde el móvil");
        }
    }

    @Test
    void a_photo_message_is_pushed_with_its_temporary_link() throws Exception {
        Chat chat = openChat();
        String screenshot = insertPhoto(chat.ana());
        try (Listener angel = new Listener(chat.angel().token())) {
            sendPhoto(chat.ana(), chat, screenshot, "captura").andExpect(status().isCreated());

            String event = angel.next();
            assertThat(event).isNotNull();
            assertThat((String) JsonPath.read(event, "$.message.kind")).isEqualTo("IMAGE");
            assertThat((String) JsonPath.read(event, "$.message.photo.id")).isEqualTo(screenshot);
            assertThat((String) JsonPath.read(event, "$.message.photo.url")).isNotEmpty();
        }
    }

    @Test
    void people_outside_the_conversation_and_failed_sends_produce_no_events() throws Exception {
        Chat chat = openChat();
        User luis = newUser();
        try (Listener stranger = new Listener(luis.token()); Listener angel = new Listener(chat.angel().token())) {
            send(chat.ana(), chat, "   ").andExpect(status().isBadRequest());       // inválido: no se guarda ni se avisa
            send(luis, chat, "intruso").andExpect(status().isNotFound());           // ajeno: tampoco

            assertThat(angel.silentFor500ms()).isTrue();
            send(chat.ana(), chat, "ahora sí").andExpect(status().isCreated());
            assertThat(angel.next()).contains("ahora sí");
            assertThat(stranger.silentFor500ms()).isTrue();
        }
    }

    @Test
    void the_socket_needs_a_valid_token() throws Exception {
        assertThatThrownBy(() -> new Listener(null)).hasRootCauseInstanceOf(Exception.class);
        assertThatThrownBy(() -> new Listener("no.es.un.token")).hasRootCauseInstanceOf(Exception.class);
    }

    @Test
    void a_browser_opens_the_socket_with_the_token_as_a_subprotocol_since_it_cannot_set_headers() throws Exception {
        Chat chat = openChat();
        try (Listener angel = new Listener(chat.angel().token(), true)) {
            assertThat(angel.session.getAcceptedProtocol()).isEqualTo("bearer");   // el token nunca se devuelve

            send(chat.ana(), chat, "hola desde el navegador").andExpect(status().isCreated());

            assertThat(angel.next()).contains("hola desde el navegador");
        }
    }

    @Test
    void a_bad_token_in_the_subprotocol_is_refused_like_in_the_header() throws Exception {
        assertThatThrownBy(() -> new Listener("no.es.un.token", true)).hasRootCauseInstanceOf(Exception.class);
    }

    @Test
    void the_subprotocol_token_is_only_read_on_websocket_upgrades_not_on_plain_requests() throws Exception {
        Chat chat = openChat();

        mvc.perform(get("/api/me").header("Sec-WebSocket-Protocol", "bearer, " + chat.ana().token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void what_the_client_writes_into_the_socket_is_ignored() throws Exception {
        Chat chat = openChat();
        try (Listener ana = new Listener(chat.ana().token())) {
            ana.session.sendMessage(new TextMessage("{\"body\":\"colado por el socket\"}"));

            assertThat(ana.silentFor500ms()).isTrue();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM messages WHERE conversation_id = ?::uuid", Integer.class, chat.conversationId())).isZero();
        }
    }

    // ------------------------------------------------------------------ utilidades

    /** Inserta una foto de {@code owner} directamente (no hace falta el almacén de archivos: el enlace se firma en local). */
    private String insertPhoto(User owner) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO photos(id, owner_id, storage_key, content_type, size_bytes, width, height) "
                + "VALUES (?, ?::uuid, ?, 'image/png', 1000, 1170, 2532)", id, owner.id(), "photos/" + owner.id() + "/" + id + ".png");
        return id.toString();
    }

    private ResultActions sendPhoto(User who, Chat chat, String photoId, String caption) throws Exception {
        String captionJson = caption == null ? "null" : "\"" + caption + "\"";
        return mvc.perform(post("/api/conversations/" + chat.conversationId() + "/messages").header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"photoId\":\"" + photoId + "\",\"body\":" + captionJson + "}"));
    }

    private ResultActions openDirect(User who, String otherUserId) throws Exception {
        return mvc.perform(post("/api/conversations").header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":\"" + otherUserId + "\"}"));
    }

    private ResultActions writeTo(User who, String conversationId, String body) throws Exception {
        return mvc.perform(post("/api/conversations/" + conversationId + "/messages").header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"" + body + "\"}"));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String adminToken() throws Exception {
        return JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@photographynow.local\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private ResultActions send(User who, Chat chat, String body) throws Exception {
        String escaped = body.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        String json = "{\"body\":\"" + escaped + "\"}";
        return mvc.perform(post("/api/conversations/" + chat.conversationId() + "/messages")
                .header("Authorization", "Bearer " + who.token()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Object lastReadOf(Chat chat, User who) {
        return jdbc.queryForObject("SELECT last_read_at FROM conversation_participants WHERE conversation_id = ?::uuid AND user_id = ?::uuid",
                Object.class, chat.conversationId(), who.id());
    }

    /** Pide una corrección de una foto nueva de {@code student} y devuelve el id de la corrección. */
    private String requestAndPhoto(User student) throws Exception {
        UUID photo = UUID.randomUUID();
        jdbc.update("INSERT INTO photos(id, owner_id, storage_key, content_type, size_bytes, width, height) "
                + "VALUES (?, ?::uuid, ?, 'image/jpeg', 1000, 4000, 3000)", photo, student.id(), "photos/" + student.id() + "/" + photo + ".jpg");
        String body = mvc.perform(post("/api/corrections").header("Authorization", "Bearer " + student.token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"photoId\":\"" + photo + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void accept(User corrector, String correctionId) throws Exception {
        mvc.perform(post("/api/corrections/" + correctionId + "/accept").header("Authorization", "Bearer " + corrector.token()))
                .andExpect(status().isOk());
    }

    private Chat openChat() throws Exception {
        User ana = newUser();
        User angel = newCorrector();
        String correction = requestAndPhoto(ana);
        accept(angel, correction);
        String conversation = JsonPath.read(mvc.perform(get("/api/conversations/by-correction/" + correction)
                .header("Authorization", "Bearer " + ana.token())).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.id");
        return new Chat(ana, angel, correction, conversation);
    }

    private User newUser() throws Exception {
        return register("u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com", false);
    }

    private User newCorrector() throws Exception {
        return register("c" + UUID.randomUUID().toString().substring(0, 8) + "@test.com", true);
    }

    private User register(String email, boolean corrector) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Test\"}")).andExpect(status().isCreated());
        if (corrector) {
            grantRole.grant(new GrantRoleUseCase.Command(email, Role.CORRECTOR));   // antes de iniciar sesión: el rol viaja en el token
        }
        String token = JsonPath.read(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.accessToken");
        String id = JsonPath.read(mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString(), "$.id");
        // Premium: sin límite de correcciones, para que el cupo del plan gratuito no estorbe a estos tests.
        jdbc.update("INSERT INTO subscriptions(user_id, plan_code, status, billing_interval, current_period_start, current_period_end) "
                + "VALUES (?::uuid, 'PREMIUM', 'ACTIVE', 'MONTH', now() - interval '1 day', now() + interval '30 days')", id);
        return new User(id, token);
    }
}
