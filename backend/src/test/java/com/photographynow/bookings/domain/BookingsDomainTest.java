package com.photographynow.bookings.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookingsDomainTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private final UUID student = UUID.randomUUID();
    private final UUID teacher = UUID.randomUUID();

    // ------------------------------------------------------------------ huecos

    @Test
    void a_slot_in_the_future_of_a_reasonable_length_is_open() {
        Instant start = NOW.plus(Duration.ofDays(1));

        Slot slot = Slot.open(teacher, start, start.plus(Duration.ofMinutes(30)), NOW);

        assertThat(slot.status()).isEqualTo(SlotStatus.OPEN);
        assertThat(slot.staffId()).isEqualTo(teacher);
        assertThat(slot.id()).isNotNull();
    }

    @Test
    void slot_lengths_between_15_and_180_minutes_in_steps_of_5_are_accepted() {
        Instant start = NOW.plus(Duration.ofDays(1));

        assertThatCode(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(15)), NOW)).doesNotThrowAnyException();
        assertThatCode(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(180)), NOW)).doesNotThrowAnyException();
        assertThatCode(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(45)), NOW)).doesNotThrowAnyException();
    }

    @Test
    void bad_slots_are_rejected() {
        Instant start = NOW.plus(Duration.ofDays(1));

        assertThatThrownBy(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(10)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // demasiado corto
        assertThatThrownBy(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(181)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // demasiado largo y no múltiplo de 5
        assertThatThrownBy(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(185)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // demasiado largo
        assertThatThrownBy(() -> Slot.open(teacher, start, start.plus(Duration.ofMinutes(32)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // no múltiplo de 5
        assertThatThrownBy(() -> Slot.open(teacher, start, start, NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // fin no posterior al inicio
        assertThatThrownBy(() -> Slot.open(teacher, start.plus(Duration.ofMinutes(30)), start, NOW))
                .isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> Slot.open(teacher, NOW.minusSeconds(60), NOW.plus(Duration.ofMinutes(30)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // ya empezó
        assertThatThrownBy(() -> Slot.open(teacher, NOW, NOW.plus(Duration.ofMinutes(30)), NOW))
                .isInstanceOf(InvalidBookingDataException.class);              // empieza ahora mismo: no es futuro
        assertThatThrownBy(() -> Slot.open(teacher, null, start, NOW)).isInstanceOf(InvalidBookingDataException.class);
    }

    // ------------------------------------------------------------------ perfil

    @Test
    void a_profile_normalises_its_text_and_sorts_its_topics() {
        StaffProfile profile = new StaffProfile(teacher, "  Profe de luz  ", "   ", false, true, null, 30, Set.of("LIGHT", "FRAMING"));

        assertThat(profile.headline()).isEqualTo("Profe de luz");
        assertThat(profile.bio()).isNull();
        assertThat(profile.sessionPriceCents()).isNull();
        assertThat(profile.topics()).containsExactly("FRAMING", "LIGHT");
    }

    @Test
    void invalid_profiles_are_rejected() {
        assertThatThrownBy(() -> new StaffProfile(teacher, " ", null, false, true, 100, 30, Set.of()))
                .isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> new StaffProfile(teacher, "x".repeat(121), null, false, true, 100, 30, Set.of()))
                .isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> new StaffProfile(teacher, "ok", null, false, true, -1, 30, Set.of()))
                .isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> new StaffProfile(teacher, "ok", null, false, true, 100, 0, Set.of()))
                .isInstanceOf(InvalidBookingDataException.class);
        assertThatCode(() -> new StaffProfile(teacher, "x".repeat(120), null, false, true, 0, 1, Set.of()))
                .doesNotThrowAnyException();   // gratis es un precio válido
    }

    // ------------------------------------------------------------------ cancelación

    @Test
    void a_student_can_cancel_a_paid_booking_up_to_24_hours_before_the_start() {
        Booking booking = booking(BookingStatus.CONFIRMED, NOW.minusSeconds(3600), NOW.plus(Duration.ofHours(24)));

        assertThatCode(() -> booking.requireCancellableBy(student, false, NOW)).doesNotThrowAnyException();   // justo 24 h
        assertThatThrownBy(() -> booking.requireCancellableBy(student, false, NOW.plusSeconds(1)))
                .isInstanceOf(BookingRuleException.class);
    }

    @Test
    void the_teacher_and_the_admin_can_cancel_at_any_time() {
        Booking booking = booking(BookingStatus.CONFIRMED, NOW.minusSeconds(3600), NOW.plus(Duration.ofHours(1)));

        assertThatCode(() -> booking.requireCancellableBy(teacher, false, NOW)).doesNotThrowAnyException();
        assertThatCode(() -> booking.requireCancellableBy(UUID.randomUUID(), true, NOW)).doesNotThrowAnyException();
    }

    @Test
    void an_unpaid_booking_can_be_cancelled_by_the_student_at_any_time() {
        Booking booking = booking(BookingStatus.PENDING_PAYMENT, NOW.minusSeconds(60), NOW.plus(Duration.ofHours(1)));

        assertThatCode(() -> booking.requireCancellableBy(student, false, NOW)).doesNotThrowAnyException();
    }

    @Test
    void finished_bookings_cannot_be_cancelled() {
        for (BookingStatus status : new BookingStatus[]{BookingStatus.CANCELLED, BookingStatus.COMPLETED, BookingStatus.NO_SHOW}) {
            Booking booking = booking(status, NOW.minusSeconds(60), NOW.plus(Duration.ofDays(3)));

            assertThatThrownBy(() -> booking.requireCancellableBy(teacher, false, NOW))
                    .isInstanceOf(BookingConflictException.class);
        }
    }

    // ------------------------------------------------------------------ ventana de pago

    @Test
    void an_unpaid_booking_expires_after_more_than_15_minutes() {
        Booking booking = booking(BookingStatus.PENDING_PAYMENT, NOW, NOW.plus(Duration.ofDays(1)));

        assertThat(booking.paymentWindowExpired(NOW.plus(Duration.ofMinutes(15)))).isFalse();   // exactamente 15: aún vale
        assertThat(booking.paymentWindowExpired(NOW.plus(Duration.ofMinutes(15)).plusMillis(1))).isTrue();
        assertThat(Booking.unpaidCutoff(NOW.plus(Duration.ofMinutes(20)))).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
    }

    @Test
    void only_pending_bookings_have_a_payment_window() {
        Booking paid = booking(BookingStatus.CONFIRMED, NOW, NOW.plus(Duration.ofDays(1)));

        assertThat(paid.paymentWindowExpired(NOW.plus(Duration.ofHours(5)))).isFalse();
    }

    // ------------------------------------------------------------------ resolver

    @Test
    void a_booking_is_resolved_only_when_confirmed_and_already_started() {
        Booking started = booking(BookingStatus.CONFIRMED, NOW.minusSeconds(7200), NOW.minusSeconds(60));
        Booking future = booking(BookingStatus.CONFIRMED, NOW.minusSeconds(7200), NOW.plusSeconds(60));
        Booking pending = booking(BookingStatus.PENDING_PAYMENT, NOW.minusSeconds(7200), NOW.minusSeconds(60));

        assertThatCode(() -> started.requireResolvable(NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> future.requireResolvable(NOW)).isInstanceOf(BookingRuleException.class);
        assertThatThrownBy(() -> pending.requireResolvable(NOW)).isInstanceOf(BookingConflictException.class);
    }

    // ------------------------------------------------------------------ textos

    @Test
    void the_meeting_url_must_be_https_with_a_host() {
        assertThat(Booking.validMeetingUrl(" https://meet.example.com/abc ")).isEqualTo("https://meet.example.com/abc");
        assertThatThrownBy(() -> Booking.validMeetingUrl("http://meet.example.com/abc")).isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> Booking.validMeetingUrl("javascript:alert(1)")).isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> Booking.validMeetingUrl("https://")).isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> Booking.validMeetingUrl("https://a b")).isInstanceOf(InvalidBookingDataException.class);
        assertThatThrownBy(() -> Booking.validMeetingUrl(" ")).isInstanceOf(InvalidBookingDataException.class);
    }

    @Test
    void a_blank_note_is_no_note_and_a_long_one_is_rejected() {
        assertThat(Booking.cleanNote("  ")).isNull();
        assertThat(Booking.cleanNote(" hola ")).isEqualTo("hola");
        assertThatThrownBy(() -> Booking.cleanNote("x".repeat(501))).isInstanceOf(InvalidBookingDataException.class);
    }

    private Booking booking(BookingStatus status, Instant createdAt, Instant startsAt) {
        return new Booking(UUID.randomUUID(), UUID.randomUUID(), student, teacher, status, 2500, "EUR", null, null,
                createdAt, null, startsAt, startsAt.plus(Duration.ofMinutes(30)));
    }
}
