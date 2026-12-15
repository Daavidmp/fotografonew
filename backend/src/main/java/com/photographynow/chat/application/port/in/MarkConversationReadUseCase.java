package com.photographynow.chat.application.port.in;

import com.photographynow.chat.domain.ConversationId;
import java.util.UUID;

/** Marcar como leídos los mensajes de una conversación (los que había hasta ahora). */
public interface MarkConversationReadUseCase {

    /** @throws com.photographynow.chat.domain.ConversationNotFoundException si no existe o no participa */
    void markRead(UUID userId, ConversationId conversationId);
}
