package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.TeacherRow;
import com.photographynow.bookings.application.port.in.ManageAvailabilityUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.bookings.application.port.out.BookingPaymentsPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.application.port.out.SlotPort;
import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.application.port.out.TeacherQueryPort;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingStatus;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.SlotStatus;
import com.photographynow.bookings.domain.StaffProfile;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de reservas. */
class BookingsTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    final MutableClock clock = new MutableClock(START);

    // "base de datos" en memoria
    final Map<UUID, Slot> slotTable = new LinkedHashMap<>();
    final Map<UUID, Booking> bookingTable = new LinkedHashMap<>();
    final Map<UUID, StaffProfile> profileTable = new HashMap<>();

    final FakeSlots slots = new FakeSlots();
    final FakeBookings bookings = new FakeBookings();
    final FakeProfiles profiles = new FakeProfiles();
    final FakeDirectory directory = new FakeDirectory();
    final FakeNotifications notifications = new FakeNotifications();
    final FakePayments payments = new FakePayments();

    final ManageStaffProfileService manageProfile = new ManageStaffProfileService(profiles);
    final ManageAvailabilityService availability = new ManageAvailabilityService(slots, profiles, clock);
    final BrowseTeachersService browse = new BrowseTeachersService(profiles, profiles, slots, directory, clock);
    final CreateBookingService create = new CreateBookingService(slots, profiles, bookings, payments, directory, clock);
    final ReadBookingsService read = new ReadBookingsService(bookings, directory);
    final CancelBookingService cancel = new CancelBookingService(bookings, payments, notifications, directory, clock);
    final ResolveBookingService resolve = new ResolveBookingService(bookings, directory, clock);
    final SetMeetingUrlService meetingUrl = new SetMeetingUrlService(bookings, directory);
    final ConfirmBookingService confirm = new ConfirmBookingService(bookings, notifications, directory);
    final ReleaseUnpaidBookingsService release = new ReleaseUnpaidBookingsService(bookings, clock);

    final UUID ana = UUID.randomUUID();
    final UUID luis = UUID.randomUUID();
    final UUID teacher = UUID.randomUUID();
    final Actor anaActor = new Actor(ana, false, false);
    final Actor luisActor = new Actor(luis, false, false);
    final Actor teacherActor = new Actor(teacher, true, false);
    final Actor adminActor = new Actor(UUID.randomUUID(), true, true);

    BookingsTestKit() {
        directory.add(ana, "Ana", true);
        directory.add(luis, "Luis", true);
        directory.add(teacher, "Profe", true);
        profileTable.put(teacher, new StaffProfile(teacher, "Profe de luz", null, false, true, 2500, 30, Set.of("LIGHT")));
    }

    /** Un hueco libre de 30 minutos que empieza dentro de {@code fromNow}. */
    Slot openSlot(Duration fromNow) {
        Instant start = clock.instant().plus(fromNow);
        return availability.add(teacherActor, List.of(new ManageAvailabilityUseCase.Interval(start, start.plus(Duration.ofMinutes(30))))).get(0);
    }

    long openSlotsAt(Instant startsAt) {
        return slotTable.values().stream().filter(s -> s.startsAt().equals(startsAt) && s.status() == SlotStatus.OPEN).count();
    }

    // ------------------------------------------------------------------ fakes

    class FakeSlots implements SlotPort {

        @Override
        public void insertAll(List<Slot> toAdd) {
            Map<UUID, Slot> before = new LinkedHashMap<>(slotTable);
            for (Slot s : toAdd) {
                boolean overlaps = slotTable.values().stream().anyMatch(o -> o.staffId().equals(s.staffId())
                        && o.status() != SlotStatus.CANCELLED
                        && s.startsAt().isBefore(o.endsAt()) && o.startsAt().isBefore(s.endsAt()));
                if (overlaps) {
                    slotTable.clear();            // como la base de datos: la transacción entera se deshace
                    slotTable.putAll(before);
                    throw new BookingConflictException("solape");
                }
                slotTable.put(s.id(), s);
            }
        }

        @Override
        public Optional<Slot> find(UUID id) {
            return Optional.ofNullable(slotTable.get(id));
        }

        @Override
        public List<Slot> findOpenFuture(UUID staffId, Instant now, int limit) {
            return slotTable.values().stream()
                    .filter(s -> s.staffId().equals(staffId) && s.status() == SlotStatus.OPEN && s.startsAt().isAfter(now))
                    .sorted(Comparator.comparing(Slot::startsAt)).limit(limit).toList();
        }

        @Override
        public List<MySlotView> findUpcomingOfStaff(UUID staffId, Instant now, int limit) {
            return slotTable.values().stream()
                    .filter(s -> s.staffId().equals(staffId) && s.startsAt().isAfter(now) && s.status() != SlotStatus.CANCELLED)
                    .sorted(Comparator.comparing(Slot::startsAt)).limit(limit)
                    .map(s -> {
                        Optional<Booking> b = bookingTable.values().stream().filter(x -> x.slotId().equals(s.id())).findFirst();
                        return new MySlotView(s.id(), s.startsAt(), s.endsAt(), s.status(),
                                b.map(Booking::id).orElse(null), b.map(Booking::status).orElse(null));
                    }).toList();
        }

        @Override
        public boolean cancelIfOpen(UUID id, UUID staffId) {
            Slot s = slotTable.get(id);
            if (s == null || !s.staffId().equals(staffId) || s.status() != SlotStatus.OPEN) {
                return false;
            }
            slotTable.put(id, new Slot(id, s.staffId(), s.startsAt(), s.endsAt(), SlotStatus.CANCELLED));
            return true;
        }

        @Override
        public boolean markBooked(UUID id, Instant now) {
            Slot s = slotTable.get(id);
            if (s == null || s.status() != SlotStatus.OPEN || !s.startsAt().isAfter(now)) {
                return false;
            }
            slotTable.put(id, new Slot(id, s.staffId(), s.startsAt(), s.endsAt(), SlotStatus.BOOKED));
            return true;
        }
    }

    class FakeBookings implements BookingPort {

        @Override
        public void insert(Booking booking) {
            bookingTable.put(booking.id(), booking);
        }

        @Override
        public Optional<Booking> find(UUID id) {
            return Optional.ofNullable(bookingTable.get(id));
        }

        @Override
        public List<Booking> findByStudent(UUID studentId, Paging paging) {
            return bookingTable.values().stream().filter(b -> b.studentId().equals(studentId))
                    .sorted(Comparator.comparing(Booking::createdAt).reversed()).toList();
        }

        @Override
        public List<Booking> findByStaff(UUID staffId, Paging paging) {
            return bookingTable.values().stream().filter(b -> b.staffId().equals(staffId))
                    .sorted(Comparator.comparing(Booking::startsAt).reversed()).toList();
        }

        @Override
        public boolean transition(UUID id, BookingStatus from, BookingStatus to) {
            Booking b = bookingTable.get(id);
            if (b == null || b.status() != from) {
                return false;
            }
            bookingTable.put(id, with(b, to, b.meetingUrl(), b.cancelledAt()));
            return true;
        }

        @Override
        public boolean setMeetingUrl(UUID id, String url) {
            Booking b = bookingTable.get(id);
            if (b == null || (b.status() != BookingStatus.PENDING_PAYMENT && b.status() != BookingStatus.CONFIRMED)) {
                return false;
            }
            bookingTable.put(id, with(b, b.status(), url, b.cancelledAt()));
            return true;
        }

        @Override
        public boolean cancel(UUID id, BookingStatus expected, Instant now) {
            Booking b = bookingTable.get(id);
            if (b == null || b.status() != expected) {
                return false;
            }
            bookingTable.put(id, with(b, BookingStatus.CANCELLED, b.meetingUrl(), now));
            reopen(b.slotId(), now);
            return true;
        }

        @Override
        public int cancelUnpaid(Instant createdBefore, Instant now) {
            List<Booking> expired = bookingTable.values().stream()
                    .filter(b -> b.status() == BookingStatus.PENDING_PAYMENT && b.createdAt().isBefore(createdBefore)).toList();
            for (Booking b : expired) {
                bookingTable.put(b.id(), with(b, BookingStatus.CANCELLED, b.meetingUrl(), now));
                reopen(b.slotId(), now);
            }
            return expired.size();
        }

        private void reopen(UUID slotId, Instant now) {
            Slot old = slotTable.get(slotId);
            slotTable.put(slotId, new Slot(slotId, old.staffId(), old.startsAt(), old.endsAt(), SlotStatus.CANCELLED));
            if (old.startsAt().isAfter(now)) {
                Slot clone = new Slot(UUID.randomUUID(), old.staffId(), old.startsAt(), old.endsAt(), SlotStatus.OPEN);
                slotTable.put(clone.id(), clone);
            }
        }

        private Booking with(Booking b, BookingStatus status, String url, Instant cancelledAt) {
            return new Booking(b.id(), b.slotId(), b.studentId(), b.staffId(), status, b.priceCents(), b.currency(), url,
                    b.note(), b.createdAt(), cancelledAt, b.startsAt(), b.endsAt());
        }
    }

    class FakeProfiles implements StaffProfilePort, TeacherQueryPort {

        final Set<String> catalog = Set.of("LIGHT", "FRAMING", "ISO");

        @Override
        public Optional<StaffProfile> find(UUID userId) {
            return Optional.ofNullable(profileTable.get(userId));
        }

        @Override
        public void save(StaffProfile profile) {
            profileTable.put(profile.userId(), profile);
        }

        @Override
        public Set<String> unknownTopics(Collection<String> codes) {
            Set<String> unknown = new TreeSet<>(codes);
            unknown.removeAll(catalog);
            return unknown;
        }

        @Override
        public List<TeacherRow> findBookable(String topic, Instant now, Paging paging) {
            List<TeacherRow> rows = new ArrayList<>();
            for (StaffProfile p : profileTable.values()) {
                if (p.acceptsBookings() && (topic == null || p.topics().contains(topic))) {
                    Instant next = slots.findOpenFuture(p.userId(), now, 1).stream().map(Slot::startsAt).findFirst().orElse(null);
                    rows.add(new TeacherRow(p.userId(), p.headline(), p.sessionPriceCents(), p.sessionMinutes(),
                            List.copyOf(p.topics()), next));
                }
            }
            return rows;
        }
    }

    static class FakeDirectory implements BookingDirectoryPort {

        private final Map<UUID, PersonRef> people = new HashMap<>();

        void add(UUID id, String name, boolean active) {
            people.put(id, new PersonRef(id, name, active));
        }

        @Override
        public Map<UUID, PersonRef> findAll(Collection<UUID> userIds) {
            Map<UUID, PersonRef> found = new HashMap<>();
            for (UUID id : userIds) {
                if (people.containsKey(id)) {
                    found.put(id, people.get(id));
                }
            }
            return found;
        }
    }

    static class FakeNotifications implements BookingNotificationsPort {

        record Sent(UUID userId, String type, UUID bookingId) {
        }

        final List<Sent> sent = new ArrayList<>();

        @Override
        public void send(UUID userId, String type, String title, String body, UUID bookingId) {
            sent.add(new Sent(userId, type, bookingId));
        }

        List<Sent> of(String type) {
            return sent.stream().filter(s -> s.type().equals(type)).toList();
        }
    }

    static class FakePayments implements BookingPaymentsPort {

        final Map<UUID, UUID> paymentByBooking = new HashMap<>();
        final List<UUID> refunded = new ArrayList<>();
        final List<Integer> amounts = new ArrayList<>();

        @Override
        public UUID createPending(UUID studentId, UUID bookingId, int amountCents, String currency) {
            UUID id = UUID.randomUUID();
            paymentByBooking.put(bookingId, id);
            amounts.add(amountCents);
            return id;
        }

        @Override
        public boolean refund(UUID bookingId) {
            refunded.add(bookingId);
            return true;
        }
    }

    static class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
