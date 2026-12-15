package com.photographynow.chat.application.port.out;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.Paging;
import java.util.List;
import java.util.UUID;

public interface ListConversationsPort {

    /** Conversaciones de una persona, la de actividad más reciente primero, con último mensaje y mensajes sin leer. */
    List<ConversationSummary> findByParticipant(UUID userId, Paging paging);
}
