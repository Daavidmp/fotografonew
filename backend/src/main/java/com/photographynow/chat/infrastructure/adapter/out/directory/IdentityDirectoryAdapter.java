package com.photographynow.chat.infrastructure.adapter.out.directory;

import com.photographynow.chat.application.ChatPerson;
import com.photographynow.chat.application.port.out.ChatDirectoryPort;
import com.photographynow.identity.application.port.in.UserDirectoryUseCase;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Único punto donde el chat toca el contexto de identidad, y solo a través de su consulta pública
 * ({@link UserDirectoryUseCase}), que no revela correos ni roles concretos. Si las cuentas pasan a ser un servicio
 * aparte, solo cambia esta clase.
 */
@Component
class IdentityDirectoryAdapter implements ChatDirectoryPort {

    private final UserDirectoryUseCase userDirectory;

    IdentityDirectoryAdapter(UserDirectoryUseCase userDirectory) {
        this.userDirectory = userDirectory;
    }

    @Override
    public Optional<ChatPerson> find(UUID userId) {
        return userDirectory.find(userId).map(entry -> new ChatPerson(entry.id(), entry.staff(), entry.active()));
    }
}
