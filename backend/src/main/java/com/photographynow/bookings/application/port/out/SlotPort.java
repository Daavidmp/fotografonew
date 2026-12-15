package com.photographynow.bookings.application.port.out;

import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.domain.Slot;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SlotPort {

    /**
     * Inserta todos los huecos en la transacción en curso.
     *
     * @throws com.photographynow.bookings.domain.BookingConflictException si alguno se solapa; quien llama debe dejar
     *                                                                     que la excepción deshaga la transacción
     */
    void insertAll(List<Slot> slots);

    Optional<Slot> find(UUID id);

    /** Huecos libres posteriores a {@code now}, en orden cronológico. */
    List<Slot> findOpenFuture(UUID staffId, Instant now, int limit);

    /** Huecos futuros del profesor no anulados, con su reserva si la tienen. */
    List<MySlotView> findUpcomingOfStaff(UUID staffId, Instant now, int limit);

    /** UPDATE condicional OPEN → CANCELLED del hueco de ese profesor. {@code false} si no estaba libre. */
    boolean cancelIfOpen(UUID id, UUID staffId);

    /** UPDATE condicional OPEN → BOOKED si empieza después de {@code now}. {@code false} si otra persona lo cogió antes. */
    boolean markBooked(UUID id, Instant now);
}
