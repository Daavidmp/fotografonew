package com.photographynow.chat.application.service;

import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.port.in.SendMessageUseCase;
import com.photographynow.chat.application.port.out.MessageEventsPort;
import com.photographynow.chat.application.port.out.ChatNotificationsPort;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.MarkReadPort;
import com.photographynow.chat.application.port.out.SaveMessagePort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationNotFoundException;
import com.photographynow.chat.domain.Message;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class SendMessageService implements SendMessageUseCase {

    private final LoadConversationPort loadConversation;
    private final SaveMessagePort saveMessage;
    private final MarkReadPort markRead;
    private final MessageEventsPort events;
    private final ChatNotificationsPort notifications;
    private final Clock clock;

    SendMessageService(LoadConversationPort loadConversation, SaveMessagePort saveMessage, MarkReadPort markRead,
                       MessageEventsPort events, ChatNotificationsPort notifications, Clock clock) {
        this.loadConversation = loadConversation;
        this.saveMessage = saveMessage;
        this.markRead = markRead;
        this.events = events;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Message send(UUID senderId, ConversationId conversationId, String body) {
        Conversation conversation = loadConversation.findById(conversationId).orElseThrow(ConversationNotFoundException::new);
        conversation.requireParticipant(senderId);

        Message message = saveMessage.save(Message.write(conversationId, senderId, body, clock.instant()));
        markRead.markRead(conversationId, senderId, message.createdAt());   // quien escribe ya ha leído hasta aquí
        events.messageSent(conversation.participants(), MessageView.textOnly(message));
        conversation.participants().stream().filter(p -> !p.equals(senderId))
                .forEach(p -> notifications.newMessage(p, conversationId.value(), senderId, false));
        return message;
    }
}
