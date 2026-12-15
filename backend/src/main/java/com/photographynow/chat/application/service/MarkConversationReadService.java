package com.photographynow.chat.application.service;

import com.photographynow.chat.application.port.in.MarkConversationReadUseCase;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.MarkReadPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationNotFoundException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class MarkConversationReadService implements MarkConversationReadUseCase {

    private final LoadConversationPort loadConversation;
    private final MarkReadPort markRead;
    private final Clock clock;

    MarkConversationReadService(LoadConversationPort loadConversation, MarkReadPort markRead, Clock clock) {
        this.loadConversation = loadConversation;
        this.markRead = markRead;
        this.clock = clock;
    }

    @Override
    public void markRead(UUID userId, ConversationId conversationId) {
        Conversation conversation = loadConversation.findById(conversationId).orElseThrow(ConversationNotFoundException::new);
        conversation.requireParticipant(userId);
        markRead.markRead(conversationId, userId, clock.instant());
    }
}
