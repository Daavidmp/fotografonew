package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.port.in.ReadBookingsUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ReadBookingsService implements ReadBookingsUseCase {

    private final BookingPort bookings;
    private final BookingDirectoryPort directory;

    ReadBookingsService(BookingPort bookings, BookingDirectoryPort directory) {
        this.bookings = bookings;
        this.directory = directory;
    }

    @Override
    public List<BookingView> mine(Actor actor, Paging paging) {
        return BookingViews.many(bookings.findByStudent(actor.userId(), paging), directory, actor);
    }

    @Override
    public List<BookingView> teaching(Actor actor, Paging paging) {
        BookingAccess.requireStaff(actor);
        return BookingViews.many(bookings.findByStaff(actor.userId(), paging), directory, actor);
    }

    @Override
    public BookingView get(Actor actor, UUID bookingId) {
        return BookingViews.one(BookingAccess.loadAsParty(bookings, bookingId, actor), directory, actor, null);
    }
}
