package com.photographynow.bookings.application.port.out;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingPort {

    void insert(Booking booking);

    Optional<Booking> find(UUID id);

    List<Booking> findByStudent(UUID studentId, Paging paging);

    List<Booking> findByStaff(UUID staffId, Paging paging);

    /** UPDATE condicional de estado: solo cambia si la reserva sigue en {@code from}. */
    boolean transition(UUID id, BookingStatus from, BookingStatus to);

    /** Fija el enlace de una reserva pendiente o confirmada. {@code false} si ya no lo está. */
    boolean setMeetingUrl(UUID id, String url);

    /**
     * Cancela la reserva si sigue en el estado {@code expected} y, en la misma transacción, devuelve su hueco a
     * libre (si aún no ha empezado). {@code false} si el estado cambió entretanto (por ejemplo, la pagaron).
     */
    boolean cancel(UUID id, BookingStatus expected, Instant now);

    /**
     * Cancela de una vez todas las reservas PENDING_PAYMENT creadas antes de {@code createdBefore} y libera sus huecos.
     *
     * @return cuántas canceló
     */
    int cancelUnpaid(Instant createdBefore, Instant now);
}
