package com.photographynow.chat.application.service;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.port.in.ListMessagesUseCase;
import com.photographynow.chat.application.port.out.ChatPhotosPort;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.LoadMessagesPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationNotFoundException;
import com.photographynow.chat.domain.Message;
import com.photographynow.chat.domain.MessageKind;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListMessagesService implements ListMessagesUseCase {

    private final LoadConversationPort loadConversation;
    private final LoadMessagesPort loadMessages;
    private final ChatPhotosPort photos;

    ListMessagesService(LoadConversationPort loadConversation, LoadMessagesPort loadMessages, ChatPhotosPort photos) {
        this.loadConversation = loadConversation;
        this.loadMessages = loadMessages;
        this.photos = photos;
    }

    @Override
    public List<MessageView> list(UUID requesterId, ConversationId conversationId, MessagePaging paging) {
        Conversation conversation = loadConversation.findById(conversationId).orElseThrow(ConversationNotFoundException::new);
        conversation.requireParticipant(requesterId);
        return loadMessages.findPage(conversationId, paging).stream().map(this::view).toList();
    }

    private MessageView view(Message message) {
        if (message.kind() != MessageKind.IMAGE) {
            return MessageView.textOnly(message);
        }
        // La firma del enlace se calcula en local, sin llamar al almacén: no encarece la lectura de la página.
        return new MessageView(message, Optional.ofNullable(message.photoId()).flatMap(photos::linkFor));
    }
}
