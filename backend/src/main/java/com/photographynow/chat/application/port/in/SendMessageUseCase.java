package com.photographynow.chat.application.port.in;

import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.Message;
import java.util.UUID;

/** Escribir un mensaje en una conversación en la que se participa. */
public interface SendMessageUseCase {

    /**
     * @throws com.photographynow.chat.domain.ConversationNotFoundException si no existe o no participa
     * @throws com.photographynow.chat.domain.InvalidMessageException       si está vacío o es demasiado largo
     */
    Message send(UUID senderId, ConversationId conversationId, String body);
}
