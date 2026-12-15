package com.photographynow.chat.application.service;

import com.photographynow.chat.application.port.in.FindConversationByCorrectionUseCase;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class FindConversationByCorrectionService implements FindConversationByCorrectionUseCase {

    private final LoadConversationPort loadConversation;

    FindConversationByCorrectionService(LoadConversationPort loadConversation) {
        this.loadConversation = loadConversation;
    }

    @Override
    public Conversation find(UUID requesterId, UUID correctionId) {
        return loadConversation.findByCorrectionId(correctionId)
                .filter(conversation -> conversation.hasParticipant(requesterId))
                .orElseThrow(ConversationNotFoundException::new);
    }
}
