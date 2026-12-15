package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.port.in.CancelBookingUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.bookings.application.port.out.BookingPaymentsPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * La cancelación es un UPDATE condicional sobre el estado que se leyó: si entretanto se pagó (o se canceló) la reserva,
 * no afecta a ninguna fila y se responde con conflicto en vez de pisar el pago. El hueco se libera en la misma transacción.
 */
@Service
@Transactional
class CancelBookingService implements CancelBookingUseCase {

    private final BookingPort bookings;
    private final BookingPaymentsPort payments;
    private final BookingNotificationsPort notifications;
    private final BookingDirectoryPort directory;
    private final Clock clock;

    CancelBookingService(BookingPort bookings, BookingPaymentsPort payments, BookingNotificationsPort notifications,
                         BookingDirectoryPort directory, Clock clock) {
        this.bookings = bookings;
        this.payments = payments;
        this.notifications = notifications;
        this.directory = directory;
        this.clock = clock;
    }

    @Override
    public BookingView cancel(Actor actor, UUID bookingId) {
        Instant now = clock.instant();
        Booking booking = BookingAccess.loadAsParty(bookings, bookingId, actor);
        booking.requireCancellableBy(actor.userId(), actor.admin(), now);

        if (!bookings.cancel(booking.id(), booking.status(), now)) {
            throw new BookingConflictException("La reserva ha cambiado de estado, vuelve a intentarlo");
        }
        if (booking.status() == BookingStatus.CONFIRMED) {
            payments.refund(booking.id());
        }

        Booking cancelled = bookings.find(booking.id()).orElse(booking);
        BookingView view = BookingViews.one(cancelled, directory, actor, null);
        notifyOthers(actor, booking, view);
        return view;
    }

    /** Avisa a la otra parte (si cancela un administrador, a las dos). */
    private void notifyOthers(Actor actor, Booking booking, BookingView view) {
        PersonRef student = view.student();
        PersonRef teacher = view.teacher();
        for (UUID recipient : List.of(booking.studentId(), booking.staffId())) {
            if (recipient.equals(actor.userId())) {
                continue;
            }
            String other = recipient.equals(booking.studentId()) ? teacher.displayName() : student.displayName();
            notifications.send(recipient, BookingNotificationsPort.CANCELLED, "Reserva cancelada",
                    other + " ha cancelado la videollamada del " + booking.startsAt(), booking.id());
        }
    }
}
