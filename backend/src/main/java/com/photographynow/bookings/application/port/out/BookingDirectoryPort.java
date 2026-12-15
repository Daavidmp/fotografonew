package com.photographynow.bookings.application.port.out;

import com.photographynow.bookings.application.PersonRef;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Nombres y estado de las personas, que son de otro contexto. Los ids que no existen no aparecen. */
public interface BookingDirectoryPort {

    Map<UUID, PersonRef> findAll(Collection<UUID> userIds);
}
