package com.photographynow.payments.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.payments.application.PaymentView;
import com.photographynow.payments.application.Paging;
import com.photographynow.payments.application.port.in.CreateBookingPaymentUseCase;
import com.photographynow.payments.application.port.out.BookingConfirmationPort;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.InvalidPaymentException;
import com.photographynow.payments.domain.Payment;
import com.photographynow.payments.domain.PaymentStatus;
import com.photographynow.payments.domain.Provider;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentsServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private final FakePayments store = new FakePayments();
    private final FakeBookings bookings = new FakeBookings();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private final CreateBookingPaymentService create = new CreateBookingPaymentService(store, clock);
    private final ConfirmPaymentService confirm = new ConfirmPaymentService(store, bookings);
    private final FailPaymentService fail = new FailPaymentService(store);
    private final RefundPaymentService refund = new RefundPaymentService(store);
    private final ListMyPaymentsService listMine = new ListMyPaymentsService(store);

    private final UUID ana = UUID.randomUUID();
    private final UUID booking = UUID.randomUUID();

    private PaymentView pending() {
        return create.create(new CreateBookingPaymentUseCase.Command(ana, booking, 2500, "EUR", Provider.STRIPE));
    }

    @Test
    void a_new_booking_payment_is_pending() {
        PaymentView payment = pending();

        assertThat(payment.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.amountCents()).isEqualTo(2500);
        assertThat(payment.bookingId()).isEqualTo(booking);
        assertThat(payment.createdAt()).isEqualTo(NOW);
        assertThat(store.table).containsKey(payment.id());
    }

    @Test
    void impossible_payments_are_rejected() {
        assertThatThrownBy(() -> create.create(new CreateBookingPaymentUseCase.Command(ana, booking, -1, "EUR", Provider.STRIPE)))
                .isInstanceOf(InvalidPaymentException.class);
        assertThatThrownBy(() -> create.create(new CreateBookingPaymentUseCase.Command(ana, booking, 100, "euro", Provider.STRIPE)))
                .isInstanceOf(InvalidPaymentException.class);
        assertThat(store.table).isEmpty();
    }

    @Test
    void confirming_marks_it_succeeded_and_confirms_the_booking() {
        PaymentView payment = pending();

        assertThat(confirm.confirm(payment.id(), "pi_1")).isTrue();

        assertThat(store.table.get(payment.id()).status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(store.table.get(payment.id()).providerPaymentId()).isEqualTo("pi_1");
        assertThat(bookings.confirmed).containsExactly(booking);
    }

    @Test
    void confirming_twice_is_idempotent_and_confirms_the_booking_only_once() {
        PaymentView payment = pending();

        assertThat(confirm.confirm(payment.id(), "pi_1")).isTrue();
        assertThat(confirm.confirm(payment.id(), "pi_1")).isTrue();

        assertThat(bookings.confirmed).hasSize(1);
    }

    @Test
    void unknown_failed_and_refunded_payments_are_not_confirmed() {
        PaymentView failed = pending();
        fail.fail(failed.id());
        PaymentView refunded = pending();
        confirm.confirm(refunded.id(), "pi_2");
        refund.refund(refunded.id());
        bookings.confirmed.clear();

        assertThat(confirm.confirm(UUID.randomUUID(), "pi_x")).isFalse();
        assertThat(confirm.confirm(failed.id(), "pi_3")).isFalse();
        assertThat(confirm.confirm(refunded.id(), "pi_2")).isFalse();
        assertThat(confirm.confirm(null, "pi_x")).isFalse();
        assertThat(bookings.confirmed).isEmpty();
    }

    @Test
    void a_provider_id_already_used_by_another_payment_is_not_accepted() {
        PaymentView first = pending();
        PaymentView second = pending();
        confirm.confirm(first.id(), "pi_same");

        assertThat(confirm.confirm(second.id(), "pi_same")).isFalse();

        assertThat(store.table.get(second.id()).status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(confirm.confirm(second.id(), "x".repeat(256))).isFalse();
    }

    @Test
    void a_payment_for_a_booking_that_is_no_longer_pending_is_refunded() {
        PaymentView payment = pending();
        bookings.stillPending = false;   // la reserva se canceló por impago antes de que llegara el cobro

        assertThat(confirm.confirm(payment.id(), "pi_late")).isTrue();

        assertThat(store.table.get(payment.id()).status()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void failing_is_idempotent_and_does_not_undo_a_succeeded_payment() {
        PaymentView failed = pending();
        PaymentView paid = pending();
        confirm.confirm(paid.id(), "pi_4");

        assertThat(fail.fail(failed.id())).isTrue();
        assertThat(fail.fail(failed.id())).isTrue();
        assertThat(fail.fail(paid.id())).isFalse();
        assertThat(fail.fail(UUID.randomUUID())).isFalse();
        assertThat(store.table.get(paid.id()).status()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    void only_succeeded_payments_are_refunded_and_it_is_idempotent() {
        PaymentView pendingPayment = pending();
        PaymentView paid = pending();
        confirm.confirm(paid.id(), "pi_5");

        assertThat(refund.refund(pendingPayment.id())).isFalse();
        assertThat(refund.refund(paid.id())).isTrue();
        assertThat(refund.refund(paid.id())).isTrue();
        assertThat(refund.refund(UUID.randomUUID())).isFalse();
        assertThat(store.table.get(pendingPayment.id()).status()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void refunding_by_booking_refunds_the_succeeded_payment_of_that_booking() {
        PaymentView payment = pending();

        assertThat(refund.refundForBooking(booking)).isFalse();      // aún pendiente: no hay nada cobrado
        confirm.confirm(payment.id(), "pi_6");
        assertThat(refund.refundForBooking(booking)).isTrue();
        assertThat(refund.refundForBooking(booking)).isFalse();      // ya reembolsado
        assertThat(refund.refundForBooking(UUID.randomUUID())).isFalse();
        assertThat(store.table.get(payment.id()).status()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void my_payments_are_only_mine() {
        PaymentView mine = pending();
        create.create(new CreateBookingPaymentUseCase.Command(UUID.randomUUID(), UUID.randomUUID(), 100, "EUR", Provider.STRIPE));

        assertThat(listMine.list(ana, Paging.of(0, 10))).extracting(PaymentView::id).containsExactly(mine.id());
        assertThat(Paging.of(0, 5000).size()).isEqualTo(100);
    }

    // ------------------------------------------------------------------ fakes

    private static class FakeBookings implements BookingConfirmationPort {

        final List<UUID> confirmed = new ArrayList<>();
        boolean stillPending = true;

        @Override
        public boolean confirmPaid(UUID bookingId) {
            if (!stillPending) {
                return false;
            }
            confirmed.add(bookingId);
            return true;
        }
    }

    private static class FakePayments implements PaymentPort {

        final Map<UUID, Payment> table = new LinkedHashMap<>();

        @Override
        public void insert(Payment payment) {
            table.put(payment.id(), payment);
        }

        @Override
        public Optional<Payment> find(UUID id) {
            return Optional.ofNullable(table.get(id));
        }

        @Override
        public List<Payment> findByUser(UUID userId, Paging paging) {
            return table.values().stream().filter(p -> p.userId().equals(userId))
                    .sorted(Comparator.comparing(Payment::createdAt).reversed()).toList();
        }

        @Override
        public boolean markSucceeded(UUID id, String providerPaymentId) {
            Payment p = table.get(id);
            if (p == null || p.status() != PaymentStatus.PENDING) {
                return false;
            }
            Set<String> used = new HashSet<>();
            table.values().stream().filter(o -> !o.id().equals(id) && o.provider() == p.provider() && o.providerPaymentId() != null)
                    .forEach(o -> used.add(o.providerPaymentId()));
            if (providerPaymentId != null && used.contains(providerPaymentId)) {
                return false;
            }
            table.put(id, with(p, PaymentStatus.SUCCEEDED, providerPaymentId));
            return true;
        }

        @Override
        public boolean transition(UUID id, PaymentStatus from, PaymentStatus to) {
            Payment p = table.get(id);
            if (p == null || p.status() != from) {
                return false;
            }
            table.put(id, with(p, to, p.providerPaymentId()));
            return true;
        }

        @Override
        public boolean refundSucceededOfBooking(UUID bookingId) {
            boolean any = false;
            for (Payment p : List.copyOf(table.values())) {
                if (bookingId.equals(p.bookingId()) && p.status() == PaymentStatus.SUCCEEDED) {
                    table.put(p.id(), with(p, PaymentStatus.REFUNDED, p.providerPaymentId()));
                    any = true;
                }
            }
            return any;
        }

        private static Payment with(Payment p, PaymentStatus status, String providerId) {
            return new Payment(p.id(), p.userId(), p.bookingId(), p.amountCents(), p.currency(), status, p.provider(),
                    providerId, p.createdAt());
        }
    }
}
