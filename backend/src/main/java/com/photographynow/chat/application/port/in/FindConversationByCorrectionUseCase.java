package com.photographynow.chat.application.port.in;

import com.photographynow.chat.domain.Conversation;
import java.util.UUID;

/** Encontrar la conversación de una corrección, para quien participa en ella. */
public interface FindConversationByCorrectionUseCase {

    /** @throws com.photographynow.chat.domain.ConversationNotFoundException si no existe (aún) o no participa */
    Conversation find(UUID requesterId, UUID correctionId);
}
