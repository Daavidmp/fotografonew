package com.photographynow.chat.application.port.out;

import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import java.util.Optional;
import java.util.UUID;

public interface LoadConversationPort {

    Optional<Conversation> findById(ConversationId id);

    Optional<Conversation> findByCorrectionId(UUID correctionId);

    /** La conversación directa entre dos personas, sea cual sea el orden en que se pasen. */
    Optional<Conversation> findDirectBetween(UUID one, UUID other);
}
