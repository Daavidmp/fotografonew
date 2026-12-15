package com.photographynow.chat.application.port.out;

import com.photographynow.chat.domain.ConversationId;
import java.time.Instant;
import java.util.UUID;

public interface MarkReadPort {

    /** Anota que {@code userId} ha leído la conversación hasta {@code at}. Nunca retrocede una lectura ya anotada. */
    void markRead(ConversationId conversationId, UUID userId, Instant at);
}
