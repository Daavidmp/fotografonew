package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.TeacherDetail;
import com.photographynow.bookings.application.TeacherRow;
import com.photographynow.bookings.application.TeacherSummary;
import com.photographynow.bookings.application.port.in.BrowseTeachersUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.SlotPort;
import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.application.port.out.TeacherQueryPort;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.StaffProfile;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BrowseTeachersService implements BrowseTeachersUseCase {

    static final int MAX_OPEN_SLOTS = 100;

    private final TeacherQueryPort teachers;
    private final StaffProfilePort profiles;
    private final SlotPort slots;
    private final BookingDirectoryPort directory;
    private final Clock clock;

    BrowseTeachersService(TeacherQueryPort teachers, StaffProfilePort profiles, SlotPort slots,
                          BookingDirectoryPort directory, Clock clock) {
        this.teachers = teachers;
        this.profiles = profiles;
        this.slots = slots;
        this.directory = directory;
        this.clock = clock;
    }

    /**
     * La cuenta activa se comprueba después de paginar (la tabla de cuentas es de identidad), así que una página puede
     * traer menos filas que {@code size} si alguien está suspendido.
     */
    @Override
    public List<TeacherSummary> list(String topic, Paging paging) {
        String filter = topic == null || topic.isBlank() ? null : topic.strip();
        List<TeacherRow> rows = teachers.findBookable(filter, clock.instant(), paging);
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, PersonRef> people = directory.findAll(rows.stream().map(TeacherRow::userId).toList());
        return rows.stream()
                .filter(row -> people.containsKey(row.userId()) && people.get(row.userId()).active())
                .map(row -> new TeacherSummary(row.userId(), people.get(row.userId()).displayName(), row.headline(),
                        row.sessionPriceCents(), row.sessionMinutes(), row.topics(), row.nextSlotAt(),
                        people.get(row.userId()).avatarUrl()))
                .toList();
    }

    @Override
    public TeacherDetail get(UUID teacherId) {
        StaffProfile profile = profiles.find(teacherId).filter(StaffProfile::acceptsBookings).orElseThrow(this::notFound);
        PersonRef person = directory.findAll(List.of(teacherId)).get(teacherId);
        if (person == null || !person.active()) {
            throw notFound();
        }
        Instant now = clock.instant();
        return new TeacherDetail(teacherId, person.displayName(), profile.headline(), profile.bio(),
                profile.sessionPriceCents(), profile.sessionMinutes(), List.copyOf(profile.topics()),
                slots.findOpenFuture(teacherId, now, MAX_OPEN_SLOTS), person.avatarUrl());
    }

    private BookingNotFoundException notFound() {
        return new BookingNotFoundException("Profesor no encontrado");
    }
}
