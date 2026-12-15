package com.photographynow.bookings.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.port.in.CreateBookingUseCase;
import com.photographynow.bookings.application.port.in.ManageAvailabilityUseCase;
import com.photographynow.bookings.application.port.in.ManageStaffProfileUseCase;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingForbiddenException;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.BookingRuleException;
import com.photographynow.bookings.domain.BookingStatus;
import com.photographynow.bookings.domain.InvalidBookingDataException;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.SlotStatus;
import com.photographynow.bookings.domain.StaffProfile;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookingsServicesTest {

    private final BookingsTestKit kit = new BookingsTestKit();

    private BookingView book(Actor who, Slot slot) {
        return kit.create.create(who, new CreateBookingUseCase.Command(slot.id(), "Quiero hablar de luz"));
    }

    // ------------------------------------------------------------------ perfil y disponibilidad

    @Test
    void only_staff_can_save_a_profile_and_unknown_topics_are_rejected() {
        var command = new ManageStaffProfileUseCase.Command("Corrector", null, true, false, null, 30, List.of("ISO"));

        assertThatThrownBy(() -> kit.manageProfile.save(kit.anaActor, command)).isInstanceOf(BookingForbiddenException.class);
        assertThatThrownBy(() -> kit.manageProfile.save(kit.teacherActor,
                new ManageStaffProfileUseCase.Command("Corrector", null, true, false, null, 30, List.of("NOPE"))))
                .isInstanceOf(InvalidBookingDataException.class).hasMessageContaining("NOPE");

        StaffProfile saved = kit.manageProfile.save(kit.teacherActor, command);

        assertThat(saved.topics()).containsExactly("ISO");
        assertThat(kit.manageProfile.get(kit.teacherActor)).isEqualTo(saved);
    }

    @Test
    void a_missing_profile_is_not_found() {
        assertThatThrownBy(() -> kit.manageProfile.get(new Actor(UUID.randomUUID(), true, false)))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    void overlapping_slots_in_one_request_create_nothing() {
        Instant start = BookingsTestKit.START.plus(Duration.ofDays(2));
        var first = new ManageAvailabilityUseCase.Interval(start, start.plus(Duration.ofMinutes(30)));
        var overlapping = new ManageAvailabilityUseCase.Interval(start.plus(Duration.ofMinutes(15)), start.plus(Duration.ofMinutes(45)));
        var fine = new ManageAvailabilityUseCase.Interval(start.plus(Duration.ofHours(5)), start.plus(Duration.ofHours(6)));

        assertThatThrownBy(() -> kit.availability.add(kit.teacherActor, List.of(fine, first, overlapping)))
                .isInstanceOf(BookingConflictException.class);

        assertThat(kit.slotTable).isEmpty();
    }

    @Test
    void contiguous_slots_are_fine_and_a_slot_overlapping_an_existing_one_is_a_conflict() {
        Instant start = BookingsTestKit.START.plus(Duration.ofDays(2));
        kit.availability.add(kit.teacherActor, List.of(
                new ManageAvailabilityUseCase.Interval(start, start.plus(Duration.ofMinutes(30))),
                new ManageAvailabilityUseCase.Interval(start.plus(Duration.ofMinutes(30)), start.plus(Duration.ofMinutes(60)))));

        assertThat(kit.slotTable).hasSize(2);
        assertThatThrownBy(() -> kit.availability.add(kit.teacherActor,
                List.of(new ManageAvailabilityUseCase.Interval(start.plus(Duration.ofMinutes(50)), start.plus(Duration.ofMinutes(80))))))
                .isInstanceOf(BookingConflictException.class);
        assertThat(kit.slotTable).hasSize(2);
    }

    @Test
    void availability_needs_a_staff_member_with_a_profile_and_at_most_50_slots() {
        Instant start = BookingsTestKit.START.plus(Duration.ofDays(2));
        var one = List.of(new ManageAvailabilityUseCase.Interval(start, start.plus(Duration.ofMinutes(30))));

        assertThatThrownBy(() -> kit.availability.add(kit.anaActor, one)).isInstanceOf(BookingForbiddenException.class);
        assertThatThrownBy(() -> kit.availability.add(new Actor(UUID.randomUUID(), true, false), one))
                .isInstanceOf(BookingRuleException.class);
        assertThatThrownBy(() -> kit.availability.add(kit.teacherActor, List.of())).isInstanceOf(InvalidBookingDataException.class);

        List<ManageAvailabilityUseCase.Interval> tooMany = new ArrayList<>();
        for (int i = 0; i < 51; i++) {
            Instant s = start.plus(Duration.ofHours(i));
            tooMany.add(new ManageAvailabilityUseCase.Interval(s, s.plus(Duration.ofMinutes(30))));
        }
        assertThatThrownBy(() -> kit.availability.add(kit.teacherActor, tooMany)).isInstanceOf(InvalidBookingDataException.class);
    }

    @Test
    void an_open_slot_can_be_removed_but_a_booked_one_cannot() {
        Slot open = kit.openSlot(Duration.ofDays(2));
        Slot taken = kit.openSlot(Duration.ofDays(3));
        book(kit.anaActor, taken);

        kit.availability.remove(kit.teacherActor, open.id());

        assertThat(kit.slotTable.get(open.id()).status()).isEqualTo(SlotStatus.CANCELLED);
        assertThatThrownBy(() -> kit.availability.remove(kit.teacherActor, taken.id())).isInstanceOf(BookingConflictException.class);
        assertThatThrownBy(() -> kit.availability.remove(kit.teacherActor, open.id())).isInstanceOf(BookingNotFoundException.class);
        assertThatThrownBy(() -> kit.availability.remove(new Actor(UUID.randomUUID(), true, false), taken.id()))
                .isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    void the_teacher_list_shows_the_next_open_slot_and_hides_suspended_accounts() {
        Slot later = kit.openSlot(Duration.ofDays(3));
        Slot sooner = kit.openSlot(Duration.ofDays(1));
        UUID suspended = UUID.randomUUID();
        kit.directory.add(suspended, "Suspendido", false);
        kit.profileTable.put(suspended, new StaffProfile(suspended, "Fuera", null, false, true, 100, 30, Set.of()));

        var list = kit.browse.list(null, Paging.of(0, 10));

        assertThat(list).singleElement().satisfies(t -> {
            assertThat(t.userId()).isEqualTo(kit.teacher);
            assertThat(t.displayName()).isEqualTo("Profe");
            assertThat(t.nextSlotAt()).isEqualTo(sooner.startsAt());
        });
        assertThat(kit.browse.get(kit.teacher).openSlots()).extracting(Slot::id).containsExactly(sooner.id(), later.id());
        assertThatThrownBy(() -> kit.browse.get(suspended)).isInstanceOf(BookingNotFoundException.class);
        assertThatThrownBy(() -> kit.browse.get(UUID.randomUUID())).isInstanceOf(BookingNotFoundException.class);
    }

    // ------------------------------------------------------------------ reservar

    @Test
    void booking_a_slot_takes_it_and_leaves_a_pending_payment_with_the_current_price() {
        Slot slot = kit.openSlot(Duration.ofDays(2));

        BookingView booking = book(kit.anaActor, slot);

        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(booking.priceCents()).isEqualTo(2500);
        assertThat(booking.paymentId()).isEqualTo(kit.payments.paymentByBooking.get(booking.id()));
        assertThat(booking.student().displayName()).isEqualTo("Ana");
        assertThat(booking.teacher().displayName()).isEqualTo("Profe");
        assertThat(booking.createdAt()).isEqualTo(BookingsTestKit.START);
        assertThat(kit.slotTable.get(slot.id()).status()).isEqualTo(SlotStatus.BOOKED);
    }

    @Test
    void the_price_is_frozen_when_booking() {
        Slot slot = kit.openSlot(Duration.ofDays(2));
        BookingView booking = book(kit.anaActor, slot);

        kit.manageProfile.save(kit.teacherActor, new ManageStaffProfileUseCase.Command("Profe de luz", null, false, true, 9900, 30, List.of()));

        assertThat(kit.read.get(kit.anaActor, booking.id()).priceCents()).isEqualTo(2500);
    }

    @Test
    void a_taken_slot_is_a_conflict_and_nothing_is_created() {
        Slot slot = kit.openSlot(Duration.ofDays(2));
        book(kit.anaActor, slot);

        assertThatThrownBy(() -> book(kit.luisActor, slot)).isInstanceOf(BookingConflictException.class);

        assertThat(kit.bookingTable).hasSize(1);
        assertThat(kit.payments.amounts).hasSize(1);
    }

    @Test
    void you_cannot_book_yourself_nor_a_teacher_without_price_nor_one_that_does_not_accept_bookings() {
        Slot slot = kit.openSlot(Duration.ofDays(2));

        assertThatThrownBy(() -> book(kit.teacherActor, slot)).isInstanceOf(BookingRuleException.class).hasMessageContaining("propio");

        kit.profileTable.put(kit.teacher, new StaffProfile(kit.teacher, "Profe", null, false, true, null, 30, Set.of()));
        assertThatThrownBy(() -> book(kit.anaActor, slot)).isInstanceOf(BookingRuleException.class).hasMessageContaining("precio");

        kit.profileTable.put(kit.teacher, new StaffProfile(kit.teacher, "Profe", null, false, false, 2500, 30, Set.of()));
        assertThatThrownBy(() -> book(kit.anaActor, slot)).isInstanceOf(BookingRuleException.class);

        assertThat(kit.slotTable.get(slot.id()).status()).isEqualTo(SlotStatus.OPEN);
        assertThat(kit.bookingTable).isEmpty();
    }

    @Test
    void an_inactive_student_a_missing_slot_and_a_started_slot_are_rejected() {
        Slot slot = kit.openSlot(Duration.ofHours(1));
        UUID banned = UUID.randomUUID();
        kit.directory.add(banned, "Baneada", false);

        assertThatThrownBy(() -> book(new Actor(banned, false, false), slot)).isInstanceOf(BookingForbiddenException.class);
        assertThatThrownBy(() -> kit.create.create(kit.anaActor, new CreateBookingUseCase.Command(UUID.randomUUID(), null)))
                .isInstanceOf(BookingNotFoundException.class);

        kit.clock.advance(Duration.ofHours(2));
        assertThatThrownBy(() -> book(kit.anaActor, slot)).isInstanceOf(BookingConflictException.class);
    }

    // ------------------------------------------------------------------ pago

    @Test
    void paying_confirms_the_booking_once_and_tells_both_people() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofDays(2)));

        assertThat(kit.confirm.confirmPaid(booking.id())).isTrue();
        assertThat(kit.confirm.confirmPaid(booking.id())).isFalse();   // ya no estaba pendiente

        assertThat(kit.bookingTable.get(booking.id()).status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(kit.notifications.of(BookingNotificationsPort.CONFIRMED)).extracting(s -> s.userId())
                .containsExactlyInAnyOrder(kit.ana, kit.teacher);
        assertThat(kit.confirm.confirmPaid(UUID.randomUUID())).isFalse();
    }

    @Test
    void an_unpaid_booking_keeps_its_slot_for_exactly_15_minutes_and_then_frees_it() {
        Slot slot = kit.openSlot(Duration.ofDays(2));
        BookingView booking = book(kit.anaActor, slot);

        kit.clock.advance(Duration.ofMinutes(15));
        assertThat(kit.release.release()).isZero();
        assertThat(kit.bookingTable.get(booking.id()).status()).isEqualTo(BookingStatus.PENDING_PAYMENT);

        kit.clock.advance(Duration.ofSeconds(1));
        assertThat(kit.release.release()).isEqualTo(1);

        assertThat(kit.bookingTable.get(booking.id()).status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(kit.bookingTable.get(booking.id()).cancelledAt()).isEqualTo(kit.clock.instant());
        assertThat(kit.slotTable.get(slot.id()).status()).isEqualTo(SlotStatus.CANCELLED);
        assertThat(kit.openSlotsAt(slot.startsAt())).isEqualTo(1);           // el hueco vuelve a estar libre
        assertThat(kit.release.release()).isZero();                          // y no se repite
        // y otra persona puede reservarlo
        Slot reopened = kit.slotTable.values().stream().filter(s -> s.status() == SlotStatus.OPEN).findFirst().orElseThrow();
        assertThat(book(kit.luisActor, reopened).status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void paid_bookings_are_never_released_and_a_late_payment_finds_the_booking_cancelled() {
        BookingView paid = book(kit.anaActor, kit.openSlot(Duration.ofDays(2)));
        BookingView unpaid = book(kit.luisActor, kit.openSlot(Duration.ofDays(3)));
        kit.confirm.confirmPaid(paid.id());

        kit.clock.advance(Duration.ofMinutes(16));

        assertThat(kit.release.release()).isEqualTo(1);
        assertThat(kit.bookingTable.get(paid.id()).status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(kit.confirm.confirmPaid(unpaid.id())).isFalse();   // quien llama (pagos) debe reembolsar
        assertThat(kit.bookingTable.get(unpaid.id()).status()).isEqualTo(BookingStatus.CANCELLED);
    }

    // ------------------------------------------------------------------ cancelar

    @Test
    void a_student_cancels_a_paid_booking_more_than_24h_ahead_with_refund_and_the_slot_reopens() {
        Slot slot = kit.openSlot(Duration.ofDays(2));
        BookingView booking = book(kit.anaActor, slot);
        kit.confirm.confirmPaid(booking.id());
        kit.notifications.sent.clear();

        BookingView cancelled = kit.cancel.cancel(kit.anaActor, booking.id());

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(kit.payments.refunded).containsExactly(booking.id());
        assertThat(kit.openSlotsAt(slot.startsAt())).isEqualTo(1);
        assertThat(kit.notifications.sent).singleElement().satisfies(s -> {
            assertThat(s.userId()).isEqualTo(kit.teacher);
            assertThat(s.type()).isEqualTo(BookingNotificationsPort.CANCELLED);
        });
    }

    @Test
    void a_student_cannot_cancel_a_paid_booking_less_than_24h_before_but_the_teacher_can() {
        Slot slot = kit.openSlot(Duration.ofHours(23));
        BookingView booking = book(kit.anaActor, slot);
        kit.confirm.confirmPaid(booking.id());
        kit.notifications.sent.clear();

        assertThatThrownBy(() -> kit.cancel.cancel(kit.anaActor, booking.id())).isInstanceOf(BookingRuleException.class);
        assertThat(kit.bookingTable.get(booking.id()).status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(kit.payments.refunded).isEmpty();

        kit.cancel.cancel(kit.teacherActor, booking.id());

        assertThat(kit.bookingTable.get(booking.id()).status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(kit.payments.refunded).containsExactly(booking.id());
        assertThat(kit.notifications.sent).singleElement().satisfies(s -> assertThat(s.userId()).isEqualTo(kit.ana));
    }

    @Test
    void the_24h_limit_moves_with_the_clock() {
        Slot slot = kit.openSlot(Duration.ofDays(3));
        BookingView booking = book(kit.anaActor, slot);
        kit.confirm.confirmPaid(booking.id());

        kit.clock.advance(Duration.ofDays(2));       // faltan 24 h justas
        BookingView cancelled = kit.cancel.cancel(kit.anaActor, booking.id());

        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cancelling_an_unpaid_booking_needs_no_refund_and_strangers_see_nothing() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofHours(3)));

        assertThatThrownBy(() -> kit.cancel.cancel(kit.luisActor, booking.id())).isInstanceOf(BookingNotFoundException.class);
        kit.cancel.cancel(kit.anaActor, booking.id());

        assertThat(kit.payments.refunded).isEmpty();
        assertThatThrownBy(() -> kit.cancel.cancel(kit.anaActor, booking.id())).isInstanceOf(BookingConflictException.class);
    }

    @Test
    void an_admin_can_cancel_and_both_people_are_told() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofHours(3)));

        kit.cancel.cancel(kit.adminActor, booking.id());

        assertThat(kit.notifications.of(BookingNotificationsPort.CANCELLED)).extracting(s -> s.userId())
                .containsExactlyInAnyOrder(kit.ana, kit.teacher);
    }

    // ------------------------------------------------------------------ completar y ausencias

    @Test
    void the_teacher_resolves_a_started_confirmed_booking_once() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofHours(1)));
        kit.confirm.confirmPaid(booking.id());

        assertThatThrownBy(() -> kit.resolve.complete(kit.teacherActor, booking.id())).isInstanceOf(BookingRuleException.class);   // aún no ha empezado
        kit.clock.advance(Duration.ofHours(1));
        assertThatThrownBy(() -> kit.resolve.complete(kit.anaActor, booking.id())).isInstanceOf(BookingForbiddenException.class);
        assertThatThrownBy(() -> kit.resolve.complete(kit.luisActor, booking.id())).isInstanceOf(BookingNotFoundException.class);

        assertThat(kit.resolve.complete(kit.teacherActor, booking.id()).status()).isEqualTo(BookingStatus.COMPLETED);
        assertThatThrownBy(() -> kit.resolve.noShow(kit.teacherActor, booking.id())).isInstanceOf(BookingConflictException.class);
    }

    @Test
    void no_show_and_unpaid_bookings() {
        BookingView paid = book(kit.anaActor, kit.openSlot(Duration.ofHours(1)));
        BookingView unpaid = book(kit.luisActor, kit.openSlot(Duration.ofHours(2)));
        kit.confirm.confirmPaid(paid.id());
        kit.clock.advance(Duration.ofHours(3));

        assertThat(kit.resolve.noShow(kit.adminActor, paid.id()).status()).isEqualTo(BookingStatus.NO_SHOW);
        assertThatThrownBy(() -> kit.resolve.complete(kit.teacherActor, unpaid.id())).isInstanceOf(BookingConflictException.class);
    }

    // ------------------------------------------------------------------ enlace y lectura

    @Test
    void the_student_sees_the_meeting_link_only_when_confirmed() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofDays(2)));

        kit.meetingUrl.set(kit.teacherActor, booking.id(), "https://meet.example.com/clase");

        assertThat(kit.read.get(kit.teacherActor, booking.id()).meetingUrl()).isEqualTo("https://meet.example.com/clase");
        assertThat(kit.read.get(kit.anaActor, booking.id()).meetingUrl()).isNull();
        kit.confirm.confirmPaid(booking.id());
        assertThat(kit.read.get(kit.anaActor, booking.id()).meetingUrl()).isEqualTo("https://meet.example.com/clase");
    }

    @Test
    void the_link_is_only_for_the_teacher_and_only_https() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofDays(2)));

        assertThatThrownBy(() -> kit.meetingUrl.set(kit.anaActor, booking.id(), "https://x.example.com")).isInstanceOf(BookingForbiddenException.class);
        assertThatThrownBy(() -> kit.meetingUrl.set(kit.luisActor, booking.id(), "https://x.example.com")).isInstanceOf(BookingNotFoundException.class);
        assertThatThrownBy(() -> kit.meetingUrl.set(kit.teacherActor, booking.id(), "http://x.example.com")).isInstanceOf(InvalidBookingDataException.class);
        kit.cancel.cancel(kit.anaActor, booking.id());
        assertThatThrownBy(() -> kit.meetingUrl.set(kit.teacherActor, booking.id(), "https://x.example.com")).isInstanceOf(BookingConflictException.class);
    }

    @Test
    void only_the_two_parties_read_a_booking_and_each_list_has_its_own() {
        BookingView booking = book(kit.anaActor, kit.openSlot(Duration.ofDays(2)));
        book(kit.luisActor, kit.openSlot(Duration.ofDays(3)));

        assertThat(kit.read.get(kit.teacherActor, booking.id()).id()).isEqualTo(booking.id());
        assertThatThrownBy(() -> kit.read.get(kit.luisActor, booking.id())).isInstanceOf(BookingNotFoundException.class);
        assertThatThrownBy(() -> kit.read.get(kit.anaActor, UUID.randomUUID())).isInstanceOf(BookingNotFoundException.class);
        assertThat(kit.read.mine(kit.anaActor, Paging.of(0, 10))).extracting(BookingView::id).containsExactly(booking.id());
        assertThat(kit.read.teaching(kit.teacherActor, Paging.of(0, 10))).hasSize(2);
        assertThatThrownBy(() -> kit.read.teaching(kit.anaActor, Paging.of(0, 10))).isInstanceOf(BookingForbiddenException.class);
    }

    @Test
    void paging_is_bounded() {
        assertThat(Paging.of(0, 100_000).size()).isEqualTo(100);
        assertThat(Paging.of(-3, 0)).isEqualTo(new Paging(0, 20));
        assertThat(new Booking(UUID.randomUUID(), UUID.randomUUID(), kit.ana, kit.teacher, BookingStatus.CONFIRMED, 1, "EUR",
                null, null, BookingsTestKit.START, null, BookingsTestKit.START, BookingsTestKit.START.plusSeconds(60)).isParty(kit.ana)).isTrue();
    }
}
