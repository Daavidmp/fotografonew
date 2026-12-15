package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.port.in.CreateBookingUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingPaymentsPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.application.port.out.SlotPort;
import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingForbiddenException;
import com.photographynow.bookings.domain.BookingNotFoundException;
import com.photographynow.bookings.domain.BookingRuleException;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.SlotStatus;
import com.photographynow.bookings.domain.StaffProfile;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Todo ocurre en una sola transacción: si falla crear el pago, el hueco vuelve a estar libre. La carrera entre
 * alumnas se resuelve con el UPDATE condicional del hueco (OPEN → BOOKED): solo una ve "1 fila afectada" y las demás
 * salen con conflicto sin haber insertado nada, así que no hay violaciones de restricción que aborten la transacción.
 */
@Service
@Transactional
class CreateBookingService implements CreateBookingUseCase {

    private final SlotPort slots;
    private final StaffProfilePort profiles;
    private final BookingPort bookings;
    private final BookingPaymentsPort payments;
    private final BookingDirectoryPort directory;
    private final Clock clock;

    CreateBookingService(SlotPort slots, StaffProfilePort profiles, BookingPort bookings, BookingPaymentsPort payments,
                         BookingDirectoryPort directory, Clock clock) {
        this.slots = slots;
        this.profiles = profiles;
        this.bookings = bookings;
        this.payments = payments;
        this.directory = directory;
        this.clock = clock;
    }

    @Override
    public BookingView create(Actor actor, Command command) {
        Instant now = clock.instant();
        PersonRef me = directory.findAll(List.of(actor.userId())).get(actor.userId());
        if (me == null || !me.active()) {
            throw new BookingForbiddenException("Tu cuenta no puede reservar");
        }
        String note = Booking.cleanNote(command.note());

        Slot slot = slots.find(command.slotId()).orElseThrow(() -> new BookingNotFoundException("Hueco no encontrado"));
        if (slot.status() != SlotStatus.OPEN || !slot.startsAt().isAfter(now)) {
            throw slotTaken();
        }
        if (slot.staffId().equals(actor.userId())) {
            throw new BookingRuleException("No puedes reservar tu propio hueco");
        }
        StaffProfile profile = profiles.find(slot.staffId()).filter(StaffProfile::acceptsBookings)
                .orElseThrow(() -> new BookingRuleException("El profesor no acepta reservas"));
        if (profile.sessionPriceCents() == null) {
            throw new BookingRuleException("El profesor aún no ha fijado precio");
        }

        if (!slots.markBooked(slot.id(), now)) {
            throw slotTaken();
        }
        Booking booking = Booking.pending(UUID.randomUUID(), slot, actor.userId(), profile.sessionPriceCents(), note, now);
        bookings.insert(booking);
        UUID paymentId = payments.createPending(actor.userId(), booking.id(), booking.priceCents(), booking.currency());
        return BookingViews.one(booking, directory, actor, paymentId);
    }

    private static BookingConflictException slotTaken() {
        return new BookingConflictException("Ese hueco ya no está disponible");
    }
}
