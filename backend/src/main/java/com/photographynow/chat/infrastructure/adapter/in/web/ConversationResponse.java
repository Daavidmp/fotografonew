package com.photographynow.chat.infrastructure.adapter.in.web;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationKind;
import java.time.Instant;
import java.util.List;

/**
 * Una conversación. {@code correctionId} solo viene en las de una corrección ({@code null} en las directas);
 * {@code unread} y {@code lastMessage} solo vienen en la lista de chats.
 */
record ConversationResponse(String id, ConversationKind kind, String correctionId, List<String> participants,
                            Instant createdAt, Integer unread, MessageResponse lastMessage) {

    static ConversationResponse from(Conversation c) {
        return new ConversationResponse(c.id().toString(), c.kind(), c.correctionId() == null ? null : c.correctionId().toString(),
                c.participants().stream().map(Object::toString).toList(), c.createdAt(), null, null);
    }

    static ConversationResponse from(ConversationSummary s) {
        Conversation c = s.conversation();
        return new ConversationResponse(c.id().toString(), c.kind(), c.correctionId() == null ? null : c.correctionId().toString(),
                c.participants().stream().map(Object::toString).toList(), c.createdAt(),
                s.unread(), s.lastMessage().map(MessageResponse::from).orElse(null));
    }
}
