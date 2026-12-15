package com.photographynow.chat.application.service;

import com.photographynow.chat.application.ConversationSummary;
import com.photographynow.chat.application.Paging;
import com.photographynow.chat.application.port.in.ListMyConversationsUseCase;
import com.photographynow.chat.application.port.out.ListConversationsPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMyConversationsService implements ListMyConversationsUseCase {

    private final ListConversationsPort listConversations;

    ListMyConversationsService(ListConversationsPort listConversations) {
        this.listConversations = listConversations;
    }

    @Override
    public List<ConversationSummary> list(UUID userId, Paging paging) {
        return listConversations.findByParticipant(userId, paging);
    }
}
