package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.port.in.ConfirmBookingUseCase;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingStatus;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ConfirmBookingService implements ConfirmBookingUseCase {

    private final BookingPort bookings;
    private final BookingNotificationsPort notifications;
    private final BookingDirectoryPort directory;

    ConfirmBookingService(BookingPort bookings, BookingNotificationsPort notifications, BookingDirectoryPort directory) {
        this.bookings = bookings;
        this.notifications = notifications;
        this.directory = directory;
    }

    @Override
    public boolean confirmPaid(UUID bookingId) {
        // Atómico: si el programador la canceló por impago justo antes, no afecta a ninguna fila y se devuelve false.
        if (!bookings.transition(bookingId, BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED)) {
            return false;
        }
        Optional<Booking> confirmed = bookings.find(bookingId);
        confirmed.ifPresent(this::notifyBoth);
        return true;
    }

    private void notifyBoth(Booking booking) {
        Map<UUID, PersonRef> people = directory.findAll(List.of(booking.studentId(), booking.staffId()));
        String student = name(people, booking.studentId());
        String teacher = name(people, booking.staffId());
        notifications.send(booking.studentId(), BookingNotificationsPort.CONFIRMED, "Reserva confirmada",
                "Tu videollamada con " + teacher + " del " + booking.startsAt() + " está confirmada", booking.id());
        notifications.send(booking.staffId(), BookingNotificationsPort.CONFIRMED, "Nueva reserva confirmada",
                student + " ha reservado una videollamada contigo el " + booking.startsAt(), booking.id());
    }

    private static String name(Map<UUID, PersonRef> people, UUID id) {
        PersonRef person = people.get(id);
        return person == null ? "Usuario" : person.displayName();
    }
}
