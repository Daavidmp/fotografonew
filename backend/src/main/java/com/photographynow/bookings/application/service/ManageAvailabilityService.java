package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.application.port.in.ManageAvailabilityUseCase;
import com.photographynow.bookings.application.port.out.SlotPort;
import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.BookingRuleException;
import com.photographynow.bookings.domain.InvalidBookingDataException;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.SlotStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageAvailabilityService implements ManageAvailabilityUseCase {

    static final int MAX_LISTED = 200;

    private final SlotPort slots;
    private final StaffProfilePort profiles;
    private final Clock clock;

    ManageAvailabilityService(SlotPort slots, StaffProfilePort profiles, Clock clock) {
        this.slots = slots;
        this.profiles = profiles;
        this.clock = clock;
    }

    @Override
    public List<Slot> add(Actor actor, List<Interval> intervals) {
        BookingAccess.requireStaff(actor);
        if (intervals == null || intervals.isEmpty()) {
            throw new InvalidBookingDataException("Indica al menos un hueco");
        }
        if (intervals.size() > MAX_PER_REQUEST) {
            throw new InvalidBookingDataException("Como máximo " + MAX_PER_REQUEST + " huecos por petición");
        }
        if (profiles.find(actor.userId()).isEmpty()) {
            throw new BookingRuleException("Crea tu perfil antes de publicar huecos");
        }
        Instant now = clock.instant();
        List<Slot> created = new ArrayList<>();
        for (Interval interval : intervals) {
            if (interval == null) {
                throw new InvalidBookingDataException("Un hueco necesita inicio y fin");
            }
            created.add(Slot.open(actor.userId(), interval.startsAt(), interval.endsAt(), now));
        }
        slots.insertAll(created);   // todo o nada: un solape lanza y la transacción entera se deshace
        return created;
    }

    @Override
    public void remove(Actor actor, UUID slotId) {
        BookingAccess.requireStaff(actor);
        if (slots.cancelIfOpen(slotId, actor.userId())) {
            return;
        }
        Slot slot = slots.find(slotId)
                .filter(s -> s.staffId().equals(actor.userId()) && s.status() != SlotStatus.CANCELLED)
                .orElseThrow(() -> new BookingNotFoundException("Hueco no encontrado"));
        if (slot.status() == SlotStatus.BOOKED) {
            throw new BookingConflictException("El hueco ya está reservado: cancela primero la reserva");
        }
        throw new BookingConflictException("El hueco cambió de estado, vuelve a intentarlo");
    }

    @Override
    @Transactional(readOnly = true)
    public List<MySlotView> list(Actor actor) {
        BookingAccess.requireStaff(actor);
        return slots.findUpcomingOfStaff(actor.userId(), clock.instant(), MAX_LISTED);
    }
}
