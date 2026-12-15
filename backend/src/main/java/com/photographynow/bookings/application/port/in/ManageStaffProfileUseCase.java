package com.photographynow.bookings.application.port.in;

import com.photographynow.bookings.application.Actor;
import com.photographynow.bookings.domain.StaffProfile;
import java.util.Collection;

/** Mi perfil de profesor o corrector. Solo el equipo (corrector, instructor, administrador). */
public interface ManageStaffProfileUseCase {

    /** Crea o actualiza mi perfil. Los temas deben existir en el catálogo. */
    StaffProfile save(Actor actor, Command command);

    /** Mi perfil; no encontrado si aún no lo he creado. */
    StaffProfile get(Actor actor);

    record Command(String headline, String bio, boolean acceptsCorrections, boolean acceptsBookings,
                   Integer sessionPriceCents, int sessionMinutes, Collection<String> topics) {
    }
}
