package com.photographynow.payments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.photographynow.bookings.TestApi;
import com.photographynow.bookings.TestApi.User;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.identity.application.port.in.GrantRoleUseCase;
import com.photographynow.payments.application.port.in.ConfirmPaymentUseCase;
import com.photographynow.payments.application.port.in.FailPaymentUseCase;
import com.photographynow.payments.application.port.in.RefundPaymentUseCase;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Pagos de reservas: se prueban los contratos públicos del contexto (los que usará el webhook del proveedor) con
 * PostgreSQL real, y que no existe ninguna puerta HTTP para dar un pago por cobrado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PaymentsApiIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired GrantRoleUseCase grantRole;
    @Autowired ConfirmPaymentUseCase confirmPayment;
    @Autowired FailPaymentUseCase failPayment;
    @Autowired RefundPaymentUseCase refundPayment;
    @MockitoBean BookingNotificationsPort notifications;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc, grantRole);
    }

    private record Booked(User student, User teacher, String bookingId, UUID paymentId, String slotId) {
    }

    /** Una reserva pendiente de pago, hecha por la API. */
    private Booked newBooking() throws Exception {
        User ana = api.student();
        User teacher = api.teacher();
        api.profile(teacher, 2500);
        String slot = api.slot(teacher, Instant.now().plus(Duration.ofDays(3)).truncatedTo(ChronoUnit.MINUTES), 30);
        String body = TestApi.bodyOf(api.book(ana, slot).andExpect(status().isCreated()));
        return new Booked(ana, teacher, JsonPath.read(body, "$.id"), UUID.fromString(JsonPath.read(body, "$.paymentId")), slot);
    }

    private String paymentStatus(UUID paymentId) {
        return jdbc.queryForObject("SELECT status FROM payments WHERE id = ?::uuid", String.class, paymentId.toString());
    }

    private String bookingStatus(String bookingId) {
        return jdbc.queryForObject("SELECT status FROM bookings WHERE id = ?::uuid", String.class, bookingId);
    }

    @Test
    void my_payments_list_the_pending_payment_of_a_new_booking() throws Exception {
        Booked b = newBooking();

        api.call(HttpMethod.GET, "/api/payments/mine", b.student(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(b.paymentId().toString()))
                .andExpect(jsonPath("$[0].bookingId").value(b.bookingId()))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].amountCents").value(2500))
                .andExpect(jsonPath("$[0].currency").value("EUR"))
                .andExpect(jsonPath("$[0].providerPaymentId").doesNotExist());
        api.call(HttpMethod.GET, "/api/payments/mine?size=100000", b.student(), null).andExpect(status().isOk());
        api.call(HttpMethod.GET, "/api/payments/mine", b.teacher(), null).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        api.call(HttpMethod.GET, "/api/payments/mine", null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void there_is_no_http_door_to_confirm_fail_or_refund_a_payment() throws Exception {
        Booked b = newBooking();
        String url = "/api/payments/" + b.paymentId();

        for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE)) {
            int status = api.call(method, url, b.student(), "{}").andReturn().getResponse().getStatus();
            assertThat(status).isIn(404, 405);
            int confirm = api.call(method, url + "/confirm", b.student(), "{}").andReturn().getResponse().getStatus();
            assertThat(confirm).isIn(404, 405);
        }
        assertThat(paymentStatus(b.paymentId())).isEqualTo("PENDING");
        assertThat(bookingStatus(b.bookingId())).isEqualTo("PENDING_PAYMENT");
    }

    @Test
    void confirming_the_payment_confirms_the_booking_and_is_idempotent() throws Exception {
        Booked b = newBooking();

        assertThat(confirmPayment.confirm(b.paymentId(), "pi_ok_1")).isTrue();
        assertThat(confirmPayment.confirm(b.paymentId(), "pi_ok_1")).isTrue();

        assertThat(paymentStatus(b.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(jdbc.queryForObject("SELECT provider_payment_id FROM payments WHERE id = ?::uuid", String.class, b.paymentId().toString()))
                .isEqualTo("pi_ok_1");
        assertThat(bookingStatus(b.bookingId())).isEqualTo("CONFIRMED");
        api.call(HttpMethod.GET, "/api/payments/mine", b.student(), null).andExpect(jsonPath("$[0].status").value("SUCCEEDED"));
        UUID booking = UUID.fromString(b.bookingId());
        verify(notifications, times(1)).send(eq(b.student().uuid()), eq("BOOKING_CONFIRMED"), anyString(), anyString(), eq(booking));
        verify(notifications, times(1)).send(eq(b.teacher().uuid()), eq("BOOKING_CONFIRMED"), anyString(), anyString(), eq(booking));
    }

    @Test
    void two_confirmations_at_once_confirm_the_booking_only_once() throws Exception {
        Booked b = newBooking();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                go.await();
                return confirmPayment.confirm(b.paymentId(), "pi_race");
            }));
        }
        go.countDown();
        for (Future<Boolean> result : results) {
            assertThat(result.get(30, TimeUnit.SECONDS)).isTrue();
        }
        pool.shutdown();

        assertThat(paymentStatus(b.paymentId())).isEqualTo("SUCCEEDED");
        assertThat(bookingStatus(b.bookingId())).isEqualTo("CONFIRMED");
        verify(notifications, times(1)).send(eq(b.student().uuid()), eq("BOOKING_CONFIRMED"), anyString(), anyString(), eq(UUID.fromString(b.bookingId())));
    }

    @Test
    void unknown_failed_and_refunded_payments_are_not_confirmed() throws Exception {
        Booked failed = newBooking();
        Booked refunded = newBooking();
        assertThat(failPayment.fail(failed.paymentId())).isTrue();
        assertThat(confirmPayment.confirm(refunded.paymentId(), "pi_ref")).isTrue();
        assertThat(refundPayment.refund(refunded.paymentId())).isTrue();

        assertThat(confirmPayment.confirm(UUID.randomUUID(), "pi_none")).isFalse();
        assertThat(confirmPayment.confirm(failed.paymentId(), "pi_late")).isFalse();
        assertThat(confirmPayment.confirm(refunded.paymentId(), "pi_ref")).isFalse();

        assertThat(paymentStatus(failed.paymentId())).isEqualTo("FAILED");
        assertThat(bookingStatus(failed.bookingId())).isEqualTo("PENDING_PAYMENT");
        assertThat(paymentStatus(refunded.paymentId())).isEqualTo("REFUNDED");
    }

    @Test
    void failing_and_refunding_follow_the_state_machine() throws Exception {
        Booked paid = newBooking();
        Booked pending = newBooking();
        confirmPayment.confirm(paid.paymentId(), "pi_sm");

        assertThat(failPayment.fail(paid.paymentId())).isFalse();            // ya cobrado: no se puede dar por fallido
        assertThat(failPayment.fail(UUID.randomUUID())).isFalse();
        assertThat(refundPayment.refund(pending.paymentId())).isFalse();     // nada cobrado: nada que reembolsar
        assertThat(refundPayment.refund(UUID.randomUUID())).isFalse();
        assertThat(refundPayment.refundForBooking(UUID.fromString(pending.bookingId()))).isFalse();

        assertThat(refundPayment.refundForBooking(UUID.fromString(paid.bookingId()))).isTrue();
        assertThat(refundPayment.refund(paid.paymentId())).isTrue();         // idempotente
        assertThat(refundPayment.refundForBooking(UUID.fromString(paid.bookingId()))).isFalse();
        assertThat(paymentStatus(paid.paymentId())).isEqualTo("REFUNDED");
        assertThat(paymentStatus(pending.paymentId())).isEqualTo("PENDING");
    }

    @Test
    void a_provider_id_cannot_be_used_by_two_payments() throws Exception {
        Booked first = newBooking();
        Booked second = newBooking();
        assertThat(confirmPayment.confirm(first.paymentId(), "pi_dup")).isTrue();

        assertThat(confirmPayment.confirm(second.paymentId(), "pi_dup")).isFalse();

        assertThat(paymentStatus(second.paymentId())).isEqualTo("PENDING");
        assertThat(bookingStatus(second.bookingId())).isEqualTo("PENDING_PAYMENT");
    }

    @Test
    void a_payment_that_arrives_after_the_booking_was_cancelled_is_refunded() throws Exception {
        Booked b = newBooking();
        api.call(HttpMethod.POST, "/api/bookings/" + b.bookingId() + "/cancel", b.student(), null).andExpect(status().isOk());

        assertThat(confirmPayment.confirm(b.paymentId(), "pi_after_cancel")).isTrue();

        assertThat(paymentStatus(b.paymentId())).isEqualTo("REFUNDED");
        assertThat(bookingStatus(b.bookingId())).isEqualTo("CANCELLED");
    }

    @Test
    void the_payment_row_is_created_in_the_same_transaction_as_the_booking() throws Exception {
        Booked b = newBooking();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM payments WHERE booking_id = ?::uuid AND subscription_id IS NULL",
                Integer.class, b.bookingId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT provider FROM payments WHERE id = ?::uuid", String.class, b.paymentId().toString()))
                .isEqualTo("STRIPE");
    }
}
