package com.photographynow.bookings.application.port.out;

import com.photographynow.bookings.domain.StaffProfile;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface StaffProfilePort {

    Optional<StaffProfile> find(UUID userId);

    /** Crea o actualiza el perfil y sustituye sus temas, todo en la transacción en curso. */
    void save(StaffProfile profile);

    /** De los códigos dados, los que no existen en el catálogo de temas. */
    Set<String> unknownTopics(Collection<String> codes);
}
