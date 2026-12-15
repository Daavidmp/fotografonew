package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.port.in.SetMeetingUrlUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingConflictException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class SetMeetingUrlService implements SetMeetingUrlUseCase {

    private final BookingPort bookings;
    private final BookingDirectoryPort directory;

    SetMeetingUrlService(BookingPort bookings, BookingDirectoryPort directory) {
        this.bookings = bookings;
        this.directory = directory;
    }

    @Override
    public BookingView set(Actor actor, UUID bookingId, String url) {
        Booking booking = BookingAccess.loadAsTeacher(bookings, bookingId, actor);
        String clean = Booking.validMeetingUrl(url);
        booking.requireMeetingUrlEditable();
        if (!bookings.setMeetingUrl(booking.id(), clean)) {
            throw new BookingConflictException("La reserva ha cambiado de estado, vuelve a intentarlo");
        }
        Booking updated = bookings.find(booking.id()).orElse(booking);
        return BookingViews.one(updated, directory, actor, null);
    }
}
