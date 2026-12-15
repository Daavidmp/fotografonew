package com.photographynow.bookings.application.service;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.BookingView;
import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.bookings.domain.Booking;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Monta las vistas de reservas poniendo nombre a las dos personas con una sola consulta al directorio. */
final class BookingViews {

    private BookingViews() {
    }

    static BookingView one(Booking booking, BookingDirectoryPort directory, Actor viewer, UUID paymentId) {
        return render(List.of(booking), directory, viewer, paymentId).get(0);
    }

    static List<BookingView> many(List<Booking> bookings, BookingDirectoryPort directory, Actor viewer) {
        return render(bookings, directory, viewer, null);
    }

    private static List<BookingView> render(List<Booking> bookings, BookingDirectoryPort directory, Actor viewer,
                                            UUID paymentId) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Set<UUID> ids = new HashSet<>();
        for (Booking booking : bookings) {
            ids.add(booking.studentId());
            ids.add(booking.staffId());
        }
        Map<UUID, PersonRef> people = directory.findAll(ids);
        return bookings.stream()
                .map(b -> BookingView.of(b, person(people, b.studentId()), person(people, b.staffId()), paymentId, viewer))
                .toList();
    }

    private static PersonRef person(Map<UUID, PersonRef> people, UUID id) {
        PersonRef found = people.get(id);
        return found != null ? found : new PersonRef(id, "Usuario", false);
    }
}
