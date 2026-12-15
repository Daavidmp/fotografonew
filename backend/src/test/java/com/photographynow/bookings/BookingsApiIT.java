package com.photographynow.bookings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.bookings.TestApi.User;
import com.photographynow.bookings.application.port.in.ReleaseUnpaidBookingsUseCase;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.payments.application.port.in.ConfirmPaymentUseCase;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Recorrido completo de las reservas: HTTP → seguridad → casos de uso → PostgreSQL real. Los avisos se sustituyen por
 * un doble (el contexto de notificaciones tiene sus propias pruebas); el directorio de identidad y los pagos son los reales.
 * El reloj es el real, así que los huecos se crean a distancias relativas a "ahora".
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookingsApiIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @Autowired ConfirmPaymentUseCase confirmPayment;
    @Autowired ReleaseUnpaidBookingsUseCase releaseUnpaid;
    @MockitoBean BookingNotificationsPort notifications;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc, grantRole);
    }

    private static Instant in(Duration d) {
        return Instant.now().plus(d).truncatedTo(ChronoUnit.MINUTES);
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    /** Reserva el hueco y devuelve el id de la reserva. */
    private String bookOk(User student, String slotId) throws Exception {
        return TestApi.idOf(api.book(student, slotId).andExpect(status().isCreated()));
    }

    /** Da por cobrado el pago pendiente de la reserva, como lo haría el webhook del proveedor. */
    private void pay(String bookingId) {
        String paymentId = jdbc.queryForObject("SELECT id::text FROM payments WHERE booking_id = ?::uuid", String.class, bookingId);
        assertThat(confirmPayment.confirm(UUID.fromString(paymentId), "pi_" + UUID.randomUUID())).isTrue();
    }

    private String statusOf(String bookingId, User who) throws Exception {
        return JsonPath.read(TestApi.bodyOf(api.call(HttpMethod.GET, "/api/bookings/" + bookingId, who, null)
                .andExpect(status().isOk())), "$.status");
    }

    private List<Map<String, Object>> jsonList(String body, String path) {
        return JsonPath.read(body, path);
    }

    // ------------------------------------------------------------------ perfil

    @Test
    void a_teacher_creates_and_updates_her_profile_and_a_student_cannot() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();

        api.call(HttpMethod.PUT, "/api/staff/me", ana, TestApi.profileJson(2500, true, "[]")).andExpect(status().isForbidden());
        api.call(HttpMethod.GET, "/api/staff/me", ana, null).andExpect(status().isForbidden());
        api.call(HttpMethod.GET, "/api/staff/me", teacher, null).andExpect(status().isNotFound());

        api.call(HttpMethod.PUT, "/api/staff/me", teacher, TestApi.profileJson(2500, true, "[\"LIGHT\",\"FRAMING\"]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Profe de luz"))
                .andExpect(jsonPath("$.sessionPriceCents").value(2500))
                .andExpect(jsonPath("$.topics", contains("FRAMING", "LIGHT")));
        api.call(HttpMethod.GET, "/api/staff/me", teacher, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.acceptsBookings").value(true));

        api.call(HttpMethod.PUT, "/api/staff/me", teacher, TestApi.profileJson(null, false, "[]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionPriceCents").value(nullValue()))
                .andExpect(jsonPath("$.topics", empty()));
        assertThat(count("SELECT count(*) FROM staff_topics WHERE user_id = ?::uuid", teacher.id())).isZero();
        assertThat(count("SELECT count(*) FROM staff_profiles WHERE user_id = ?::uuid", teacher.id())).isEqualTo(1);
    }

    @Test
    void invalid_profiles_are_rejected_with_400() throws Exception {
        User teacher = api.teacher();

        api.call(HttpMethod.PUT, "/api/staff/me", teacher, TestApi.profileJson(2500, true, "[\"NO_EXISTE\"]")).andExpect(status().isBadRequest());
        api.call(HttpMethod.PUT, "/api/staff/me", teacher, TestApi.profileJson(-5, true, "[]")).andExpect(status().isBadRequest());
        api.call(HttpMethod.PUT, "/api/staff/me", teacher, "{\"headline\":\" \",\"acceptsBookings\":true}").andExpect(status().isBadRequest());
        api.call(HttpMethod.PUT, "/api/staff/me", teacher,
                "{\"headline\":\"" + "x".repeat(121) + "\",\"acceptsBookings\":true}").andExpect(status().isBadRequest());
        api.call(HttpMethod.GET, "/api/staff/me", teacher, null).andExpect(status().isNotFound());   // no quedó nada a medias
    }

    // ------------------------------------------------------------------ escaparate

    @Test
    void the_teacher_list_shows_price_topics_and_the_next_free_slot() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        User hidden = api.teacher();          // no acepta reservas
        User withoutProfile = api.teacher();
        api.profile(teacher, 3000);
        api.call(HttpMethod.PUT, "/api/staff/me", hidden, TestApi.profileJson(3000, false, "[\"LIGHT\"]")).andExpect(status().isOk());
        Instant later = in(Duration.ofDays(3));
        Instant sooner = in(Duration.ofDays(1));
        String laterId = api.slot(teacher, later, 30);
        String soonerId = api.slot(teacher, sooner, 30);
        api.slot(hidden, sooner, 30);

        String body = TestApi.bodyOf(api.call(HttpMethod.GET, "/api/teachers?topic=LIGHT&size=100", ana, null).andExpect(status().isOk()));

        List<Map<String, Object>> mine = jsonList(body, "$[?(@.userId=='" + teacher.id() + "')]");
        assertThat(mine).hasSize(1);
        assertThat(mine.get(0)).containsEntry("displayName", "Profe Test").containsEntry("headline", "Profe de luz")
                .containsEntry("sessionPriceCents", 3000).containsEntry("sessionMinutes", 30);
        assertThat(mine.get(0).get("topics")).isEqualTo(List.of("LIGHT"));
        assertThat(Instant.parse((String) mine.get(0).get("nextSlotAt"))).isEqualTo(sooner);
        assertThat(jsonList(body, "$[?(@.userId=='" + hidden.id() + "')]")).isEmpty();
        assertThat(jsonList(body, "$[?(@.userId=='" + withoutProfile.id() + "')]")).isEmpty();

        api.call(HttpMethod.GET, "/api/teachers?topic=ISO&size=100&page=0", ana, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.userId=='" + teacher.id() + "')]", empty()));
        api.call(HttpMethod.GET, "/api/teachers?size=100000", ana, null).andExpect(status().isOk());

        api.call(HttpMethod.GET, "/api/teachers/" + teacher.id(), ana, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Profe Test"))
                .andExpect(jsonPath("$.bio").value("Hola"))
                .andExpect(jsonPath("$.openSlots", hasSize(2)))
                .andExpect(jsonPath("$.openSlots[0].id").value(soonerId))
                .andExpect(jsonPath("$.openSlots[1].id").value(laterId));
        api.call(HttpMethod.GET, "/api/teachers/" + hidden.id(), ana, null).andExpect(status().isNotFound());
        api.call(HttpMethod.GET, "/api/teachers/" + withoutProfile.id(), ana, null).andExpect(status().isNotFound());
        api.call(HttpMethod.GET, "/api/teachers/" + UUID.randomUUID(), ana, null).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ disponibilidad

    @Test
    void overlapping_slots_are_a_409_and_leave_nothing_half_done() throws Exception {
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        Instant start = in(Duration.ofDays(2));
        String sql = "SELECT count(*) FROM availability_slots WHERE staff_id = ?::uuid";

        // dos huecos que se pisan dentro de la misma petición: no se crea ninguno
        String clash = "{\"slots\":[" + TestApi.slotJson(start.plus(Duration.ofHours(5)), 30) + "," + TestApi.slotJson(start, 30) + ","
                + TestApi.slotJson(start.plus(Duration.ofMinutes(15)), 30) + "]}";
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, clash).andExpect(status().isConflict());
        assertThat(count(sql, teacher.id())).isZero();

        api.slot(teacher, start, 30);
        assertThat(count(sql, teacher.id())).isEqualTo(1);

        // uno bueno y otro que pisa el que ya existe: no se crea ninguno de los dos
        String half = "{\"slots\":[" + TestApi.slotJson(start.plus(Duration.ofHours(3)), 30) + ","
                + TestApi.slotJson(start.plus(Duration.ofMinutes(10)), 30) + "]}";
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, half).andExpect(status().isConflict());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, TestApi.slotJson(start.plus(Duration.ofMinutes(29)), 30))
                .andExpect(status().isConflict());
        assertThat(count(sql, teacher.id())).isEqualTo(1);

        // contiguo sí; y varios a la vez
        String several = "{\"slots\":[" + TestApi.slotJson(start.plus(Duration.ofMinutes(30)), 30) + ","
                + TestApi.slotJson(start.plus(Duration.ofHours(4)), 60) + "]}";
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, several).andExpect(status().isCreated()).andExpect(jsonPath("$", hasSize(2)));
        assertThat(count(sql, teacher.id())).isEqualTo(3);
    }

    @Test
    void invalid_slots_and_forbidden_callers_are_rejected() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        User noProfile = api.teacher();
        api.profile(teacher, 2500);
        Instant start = in(Duration.ofDays(2));

        api.call(HttpMethod.POST, "/api/staff/me/slots", ana, TestApi.slotJson(start, 30)).andExpect(status().isForbidden());
        api.call(HttpMethod.POST, "/api/staff/me/slots", noProfile, TestApi.slotJson(start, 30)).andExpect(status().isUnprocessableContent());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, TestApi.slotJson(in(Duration.ofDays(-1)), 30)).andExpect(status().isBadRequest());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, TestApi.slotJson(start, 7)).andExpect(status().isBadRequest());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, TestApi.slotJson(start, 10)).andExpect(status().isBadRequest());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, TestApi.slotJson(start, 185)).andExpect(status().isBadRequest());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, "{}").andExpect(status().isBadRequest());
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, "{\"slots\":[]}").andExpect(status().isBadRequest());

        List<String> fiftyOne = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            fiftyOne.add(TestApi.slotJson(start.plus(Duration.ofHours(i)), 30));
        }
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, "{\"slots\":[" + String.join(",", fiftyOne) + "]}").andExpect(status().isBadRequest());
        assertThat(count("SELECT count(*) FROM availability_slots WHERE staff_id = ?::uuid", teacher.id())).isZero();

        // 50 sí caben
        api.call(HttpMethod.POST, "/api/staff/me/slots", teacher, "{\"slots\":[" + String.join(",", fiftyOne.subList(0, 50)) + "]}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$", hasSize(50)));
    }

    @Test
    void an_open_slot_is_removed_but_a_booked_one_is_not() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        User other = api.teacher();
        api.profile(teacher, 2500);
        api.profile(other, 2500);
        String open = api.slot(teacher, in(Duration.ofDays(2)), 30);
        String taken = api.slot(teacher, in(Duration.ofDays(3)), 30);
        bookOk(ana, taken);

        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + open, ana, null).andExpect(status().isForbidden());
        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + open, other, null).andExpect(status().isNotFound());   // no es suyo
        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + open, teacher, null).andExpect(status().isNoContent());
        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + open, teacher, null).andExpect(status().isNotFound());   // ya retirado
        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + taken, teacher, null).andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, open)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, taken)).isEqualTo("BOOKED");
    }

    @Test
    void my_slots_show_the_booking_that_holds_them() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String free = api.slot(teacher, in(Duration.ofDays(2)), 30);
        String taken = api.slot(teacher, in(Duration.ofDays(3)), 30);
        String booking = bookOk(ana, taken);

        String body = TestApi.bodyOf(api.call(HttpMethod.GET, "/api/staff/me/slots", teacher, null).andExpect(status().isOk()));

        assertThat(jsonList(body, "$[?(@.id=='" + free + "')]").get(0)).containsEntry("status", "OPEN").containsEntry("bookingId", null);
        assertThat(jsonList(body, "$[?(@.id=='" + taken + "')]").get(0)).containsEntry("status", "BOOKED")
                .containsEntry("bookingId", booking).containsEntry("bookingStatus", "PENDING_PAYMENT");
        api.call(HttpMethod.GET, "/api/staff/me/slots", ana, null).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ reservar

    @Test
    void booking_leaves_a_pending_payment_with_the_price_of_that_moment() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String slot = api.slot(teacher, in(Duration.ofDays(2)), 30);

        String body = TestApi.bodyOf(api.book(ana, slot).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.priceCents").value(2500))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.paymentId").value(notNullValue()))
                .andExpect(jsonPath("$.student.displayName").value("Alumna Test"))
                .andExpect(jsonPath("$.teacher.displayName").value("Profe Test"))
                .andExpect(jsonPath("$.note").value("Quiero hablar de luz"))
                .andExpect(jsonPath("$.meetingUrl").value(nullValue())));
        String bookingId = JsonPath.read(body, "$.id");
        String paymentId = JsonPath.read(body, "$.paymentId");

        assertThat(jdbc.queryForMap("SELECT status, amount_cents, user_id::text AS uid FROM payments WHERE id = ?::uuid", paymentId))
                .containsEntry("status", "PENDING").containsEntry("amount_cents", 2500).containsEntry("uid", ana.id());
        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, slot)).isEqualTo("BOOKED");

        // el profesor sube el precio después: la reserva conserva el que tenía
        api.call(HttpMethod.PUT, "/api/staff/me", teacher, TestApi.profileJson(4000, true, "[\"LIGHT\"]")).andExpect(status().isOk());
        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, ana, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.priceCents").value(2500));
        assertThat(count("SELECT price_cents FROM bookings WHERE id = ?::uuid", bookingId)).isEqualTo(2500);
    }

    @Test
    void a_slot_that_is_already_taken_is_a_409() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String slot = api.slot(teacher, in(Duration.ofDays(2)), 30);
        bookOk(ana, slot);

        api.book(luis, slot).andExpect(status().isConflict());
        api.book(ana, slot).andExpect(status().isConflict());

        assertThat(count("SELECT count(*) FROM bookings WHERE slot_id = ?::uuid", slot)).isEqualTo(1);
    }

    @Test
    void eight_students_race_for_one_slot_and_only_one_wins() throws Exception {
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String slot = api.slot(teacher, in(Duration.ofDays(2)), 30);
        List<User> students = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            students.add(api.student());
        }

        ExecutorService pool = Executors.newFixedThreadPool(students.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (User student : students) {
            results.add(pool.submit(() -> {
                go.await();
                return api.book(student, slot).andReturn().getResponse().getStatus();
            }));
        }
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(7);
        assertThat(count("SELECT count(*) FROM bookings WHERE slot_id = ?::uuid", slot)).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM payments p JOIN bookings b ON b.id = p.booking_id WHERE b.slot_id = ?::uuid", slot)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, slot)).isEqualTo("BOOKED");
    }

    @Test
    void you_cannot_book_yourself_nor_a_teacher_without_price_nor_a_missing_slot() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        User free = api.teacher();
        api.profile(teacher, 2500);
        api.call(HttpMethod.PUT, "/api/staff/me", free, TestApi.profileJson(null, true, "[]")).andExpect(status().isOk());
        String own = api.slot(teacher, in(Duration.ofDays(2)), 30);
        String noPrice = api.slot(free, in(Duration.ofDays(2)), 30);

        api.book(teacher, own).andExpect(status().isUnprocessableContent());
        api.book(ana, noPrice).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("El profesor aún no ha fijado precio"));
        api.book(ana, UUID.randomUUID().toString()).andExpect(status().isNotFound());
        api.call(HttpMethod.POST, "/api/bookings", ana, "{}").andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, noPrice)).isEqualTo("OPEN");
        assertThat(count("SELECT count(*) FROM bookings WHERE slot_id IN (?::uuid, ?::uuid)", own, noPrice)).isZero();
    }

    // ------------------------------------------------------------------ pago, enlace y notificaciones

    @Test
    void paying_confirms_the_booking_and_notifies_both_people() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofDays(2)), 30));

        pay(bookingId);

        assertThat(statusOf(bookingId, ana)).isEqualTo("CONFIRMED");
        UUID booking = UUID.fromString(bookingId);
        verify(notifications).send(eq(ana.uuid()), eq("BOOKING_CONFIRMED"), anyString(), anyString(), eq(booking));
        verify(notifications).send(eq(teacher.uuid()), eq("BOOKING_CONFIRMED"), anyString(), anyString(), eq(booking));
    }

    @Test
    void the_teacher_sets_the_meeting_link_and_the_student_sees_it_once_confirmed() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofDays(2)), 30));
        String url = "{\"url\":\"https://meet.example.com/clase-1\"}";

        api.call(HttpMethod.PUT, "/api/bookings/" + bookingId + "/meeting-url", teacher, "{\"url\":\"http://meet.example.com/x\"}").andExpect(status().isBadRequest());
        api.call(HttpMethod.PUT, "/api/bookings/" + bookingId + "/meeting-url", teacher, "{}").andExpect(status().isBadRequest());
        api.call(HttpMethod.PUT, "/api/bookings/" + bookingId + "/meeting-url", ana, url).andExpect(status().isForbidden());
        api.call(HttpMethod.PUT, "/api/bookings/" + bookingId + "/meeting-url", luis, url).andExpect(status().isNotFound());
        api.call(HttpMethod.PUT, "/api/bookings/" + bookingId + "/meeting-url", teacher, url).andExpect(status().isOk())
                .andExpect(jsonPath("$.meetingUrl").value("https://meet.example.com/clase-1"));

        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, ana, null).andExpect(jsonPath("$.meetingUrl").value(nullValue()));   // aún sin pagar
        pay(bookingId);
        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, ana, null).andExpect(jsonPath("$.meetingUrl").value("https://meet.example.com/clase-1"));
    }

    // ------------------------------------------------------------------ cancelar

    @Test
    void cancelling_more_than_24h_ahead_refunds_reopens_the_slot_and_tells_the_teacher() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        Instant start = in(Duration.ofDays(3));
        String slot = api.slot(teacher, start, 30);
        String bookingId = bookOk(ana, slot);
        pay(bookingId);

        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", luis, null).andExpect(status().isNotFound());
        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", ana, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.cancelledAt").value(notNullValue()));

        assertThat(jdbc.queryForObject("SELECT status FROM payments WHERE booking_id = ?::uuid", String.class, bookingId)).isEqualTo("REFUNDED");
        verify(notifications).send(eq(teacher.uuid()), eq("BOOKING_CANCELLED"), anyString(), anyString(), eq(UUID.fromString(bookingId)));
        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, slot)).isEqualTo("CANCELLED");
        assertThat(count("SELECT count(*) FROM availability_slots WHERE staff_id = ?::uuid AND status = 'OPEN' AND starts_at = ?::timestamptz",
                teacher.id(), start.toString())).isEqualTo(1);
        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", ana, null).andExpect(status().isConflict());

        // el hueco liberado se puede volver a reservar
        String detail = TestApi.bodyOf(api.call(HttpMethod.GET, "/api/teachers/" + teacher.id(), luis, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.openSlots", hasSize(1))));
        String reopened = JsonPath.read(detail, "$.openSlots[0].id");
        assertThat(reopened).isNotEqualTo(slot);
        bookOk(luis, reopened);
    }

    @Test
    void within_24h_the_student_cannot_cancel_a_paid_booking_but_the_teacher_can() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofHours(3)), 30));
        pay(bookingId);

        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", ana, null).andExpect(status().isUnprocessableContent());
        assertThat(statusOf(bookingId, ana)).isEqualTo("CONFIRMED");

        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(jdbc.queryForObject("SELECT status FROM payments WHERE booking_id = ?::uuid", String.class, bookingId)).isEqualTo("REFUNDED");
        verify(notifications).send(eq(ana.uuid()), eq("BOOKING_CANCELLED"), anyString(), anyString(), eq(UUID.fromString(bookingId)));
    }

    @Test
    void an_unpaid_booking_can_be_cancelled_by_the_student_without_refund() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofHours(3)), 30));

        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", ana, null).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT status FROM payments WHERE booking_id = ?::uuid", String.class, bookingId)).isEqualTo("PENDING");
    }

    // ------------------------------------------------------------------ impagadas

    @Test
    void unpaid_bookings_older_than_15_minutes_are_released_by_the_job() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        Instant oldStart = in(Duration.ofDays(2));
        String oldSlot = api.slot(teacher, oldStart, 30);
        String freshSlot = api.slot(teacher, in(Duration.ofDays(3)), 30);
        String paidSlot = api.slot(teacher, in(Duration.ofDays(4)), 30);
        String old = bookOk(ana, oldSlot);
        String fresh = bookOk(luis, freshSlot);
        String paid = bookOk(api.student(), paidSlot);
        pay(paid);
        // el reloj de la aplicación es el real: se envejecen las reservas en la base de datos
        jdbc.update("UPDATE bookings SET created_at = created_at - interval '16 minutes' WHERE id IN (?::uuid, ?::uuid)", old, paid);
        jdbc.update("UPDATE bookings SET created_at = created_at - interval '10 minutes' WHERE id = ?::uuid", fresh);

        releaseUnpaid.release();

        assertThat(statusOf(old, ana)).isEqualTo("CANCELLED");
        assertThat(statusOf(fresh, luis)).isEqualTo("PENDING_PAYMENT");
        assertThat(jdbc.queryForObject("SELECT status FROM bookings WHERE id = ?::uuid", String.class, paid)).isEqualTo("CONFIRMED");
        assertThat(jdbc.queryForObject("SELECT status FROM availability_slots WHERE id = ?::uuid", String.class, oldSlot)).isEqualTo("CANCELLED");
        assertThat(count("SELECT count(*) FROM availability_slots WHERE staff_id = ?::uuid AND status = 'OPEN' AND starts_at = ?::timestamptz",
                teacher.id(), oldStart.toString())).isEqualTo(1);
        assertThat(releaseUnpaid.release()).isZero();
    }

    // ------------------------------------------------------------------ completar y ausencias

    @Test
    void the_teacher_completes_or_marks_no_show_once_the_session_has_started() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String slotA = api.slot(teacher, in(Duration.ofDays(2)), 30);
        String slotB = api.slot(teacher, in(Duration.ofDays(3)), 30);
        String slotC = api.slot(teacher, in(Duration.ofDays(4)), 30);
        String a = bookOk(ana, slotA);
        String b = bookOk(luis, slotB);
        String c = bookOk(ana, slotC);
        pay(a);
        pay(b);
        pay(c);

        // C no ha empezado: no se puede resolver
        api.call(HttpMethod.POST, "/api/bookings/" + c + "/complete", teacher, null).andExpect(status().isUnprocessableContent());
        // A y B ya han empezado (se adelantan sus huecos en la base de datos, en horas distintas para no solaparse)
        jdbc.update("UPDATE availability_slots SET starts_at = now() - interval '4 hours', ends_at = now() - interval '210 minutes' WHERE id = ?::uuid", slotA);
        jdbc.update("UPDATE availability_slots SET starts_at = now() - interval '2 hours', ends_at = now() - interval '90 minutes' WHERE id = ?::uuid", slotB);

        api.call(HttpMethod.POST, "/api/bookings/" + a + "/complete", ana, null).andExpect(status().isForbidden());
        api.call(HttpMethod.POST, "/api/bookings/" + a + "/no-show", ana, null).andExpect(status().isForbidden());
        api.call(HttpMethod.POST, "/api/bookings/" + a + "/complete", luis, null).andExpect(status().isNotFound());
        api.call(HttpMethod.POST, "/api/bookings/" + a + "/complete", teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        api.call(HttpMethod.POST, "/api/bookings/" + a + "/complete", teacher, null).andExpect(status().isConflict());
        api.call(HttpMethod.POST, "/api/bookings/" + b + "/no-show", teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_SHOW"));
        api.call(HttpMethod.POST, "/api/bookings/" + b + "/cancel", teacher, null).andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ lectura

    @Test
    void only_the_two_parties_read_a_booking_and_each_one_lists_her_own() throws Exception {
        User ana = api.student();
        User luis = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofDays(2)), 30));
        bookOk(luis, api.slot(teacher, in(Duration.ofDays(3)), 30));

        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, ana, null).andExpect(status().isOk());
        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, teacher, null).andExpect(status().isOk());
        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, luis, null).andExpect(status().isNotFound());
        api.call(HttpMethod.GET, "/api/bookings/" + UUID.randomUUID(), ana, null).andExpect(status().isNotFound());

        api.call(HttpMethod.GET, "/api/bookings/mine", ana, null).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].id").value(bookingId))
                .andExpect(jsonPath("$[0].teacher.displayName").value("Profe Test"));
        api.call(HttpMethod.GET, "/api/staff/me/bookings", teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].student.displayName").value("Alumna Test"));
        api.call(HttpMethod.GET, "/api/staff/me/bookings", ana, null).andExpect(status().isForbidden());
        api.call(HttpMethod.GET, "/api/bookings/mine", teacher, null).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void an_admin_can_read_and_cancel_any_booking() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        User admin = api.admin();
        api.profile(teacher, 2500);
        String bookingId = bookOk(ana, api.slot(teacher, in(Duration.ofDays(2)), 30));

        api.call(HttpMethod.GET, "/api/bookings/" + bookingId, admin, null).andExpect(status().isOk());
        api.call(HttpMethod.POST, "/api/bookings/" + bookingId + "/cancel", admin, null).andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ seguridad

    @Test
    void every_endpoint_needs_a_token() throws Exception {
        String id = UUID.randomUUID().toString();

        api.call(HttpMethod.GET, "/api/teachers", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/teachers/" + id, null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.PUT, "/api/staff/me", null, TestApi.profileJson(1, true, "[]")).andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/staff/me", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.POST, "/api/staff/me/slots", null, TestApi.slotJson(in(Duration.ofDays(2)), 30)).andExpect(status().isUnauthorized());
        api.call(HttpMethod.DELETE, "/api/staff/me/slots/" + id, null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/staff/me/slots", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/staff/me/bookings", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.POST, "/api/bookings", null, "{\"slotId\":\"" + id + "\"}").andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/bookings/mine", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.GET, "/api/bookings/" + id, null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.POST, "/api/bookings/" + id + "/cancel", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.POST, "/api/bookings/" + id + "/complete", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.POST, "/api/bookings/" + id + "/no-show", null, null).andExpect(status().isUnauthorized());
        api.call(HttpMethod.PUT, "/api/bookings/" + id + "/meeting-url", null, "{\"url\":\"https://a.example.com\"}").andExpect(status().isUnauthorized());
    }
}
