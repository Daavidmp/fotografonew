package com.photographynow.bookings.infrastructure.adapter.out.directory;

import com.photographynow.bookings.application.PersonRef;
import com.photographynow.bookings.application.port.out.BookingDirectoryPort;
import com.photographynow.identity.application.port.in.UserDirectoryUseCase;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde las reservas tocan el contexto de identidad, y solo a través de su consulta pública
 * ({@link UserDirectoryUseCase}). Si las cuentas pasan a ser un servicio aparte, solo cambia esta clase.
 */
@Component("bookingsIdentityDirectoryAdapter")
class IdentityDirectoryAdapter implements BookingDirectoryPort {

    private final UserDirectoryUseCase userDirectory;

    IdentityDirectoryAdapter(UserDirectoryUseCase userDirectory) {
        this.userDirectory = userDirectory;
    }

    @Override
    public Map<UUID, PersonRef> findAll(Collection<UUID> userIds) {
        Map<UUID, PersonRef> people = new HashMap<>();
        if (userIds.isEmpty()) {
            return people;
        }
        for (UserDirectoryUseCase.DirectoryEntry entry : userDirectory.findAll(userIds)) {
            people.put(entry.id(), new PersonRef(entry.id(), entry.displayName(), entry.active(), entry.avatarUrl()));
        }
        return people;
    }
}
