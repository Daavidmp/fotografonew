package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.domain.Slot;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Disponibilidad del profesor: publicar, retirar y ver sus huecos. Solo el equipo, y solo los suyos. */
public interface ManageAvailabilityUseCase {

    int MAX_PER_REQUEST = 50;

    /** Todo o nada: si alguno se solapa con otro (o con otro de la misma petición), no se crea ninguno. */
    List<Slot> add(Actor actor, List<Interval> intervals);

    /** Retira un hueco libre. Si ya está reservado, conflicto; si no es suyo o no existe, no encontrado. */
    void remove(Actor actor, UUID slotId);

    /** Sus huecos futuros no anulados, con la reserva que los ocupa. */
    List<MySlotView> list(Actor actor);

    record Interval(Instant startsAt, Instant endsAt) {
    }
}
