package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.port.in.ResolveBookingUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingStatus;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ResolveBookingService implements ResolveBookingUseCase {

    private final BookingPort bookings;
    private final BookingDirectoryPort directory;
    private final Clock clock;

    ResolveBookingService(BookingPort bookings, BookingDirectoryPort directory, Clock clock) {
        this.bookings = bookings;
        this.directory = directory;
        this.clock = clock;
    }

    @Override
    public BookingView complete(Actor actor, UUID bookingId) {
        return resolve(actor, bookingId, BookingStatus.COMPLETED);
    }

    @Override
    public BookingView noShow(Actor actor, UUID bookingId) {
        return resolve(actor, bookingId, BookingStatus.NO_SHOW);
    }

    private BookingView resolve(Actor actor, UUID bookingId, BookingStatus to) {
        Booking booking = BookingAccess.loadAsTeacher(bookings, bookingId, actor);
        booking.requireResolvable(clock.instant());
        if (!bookings.transition(booking.id(), BookingStatus.CONFIRMED, to)) {
            throw new BookingConflictException("La reserva ha cambiado de estado, vuelve a intentarlo");
        }
        Booking updated = bookings.find(booking.id()).orElse(booking);
        return BookingViews.one(updated, directory, actor, null);
    }
}
