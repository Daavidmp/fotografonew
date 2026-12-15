package com.photographynow.chat.application.port.out;

import com.photographynow.chat.application.ChatPerson;
import java.util.Optional;
import java.util.UUID;

/** Lo que el chat necesita saber de las personas, que viven en otro contexto. */
public interface ChatDirectoryPort {

    /** Vacío si la persona no existe. */
    Optional<ChatPerson> find(UUID userId);
}
