package com.photographynow.chat.application.service;

import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.port.in.SendPhotoMessageUseCase;
import com.photographynow.chat.application.port.out.ChatNotificationsPort;
import com.photographynow.chat.application.port.out.ChatPhotosPort;
import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.MarkReadPort;
import com.photographynow.chat.application.port.out.MessageEventsPort;
import com.photographynow.chat.application.port.out.SaveMessagePort;
import com.photographynow.chat.domain.AttachmentNotAvailableException;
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
class SendPhotoMessageService implements SendPhotoMessageUseCase {

    private final LoadConversationPort loadConversation;
    private final ChatPhotosPort photos;
    private final SaveMessagePort saveMessage;
    private final MarkReadPort markRead;
    private final MessageEventsPort events;
    private final ChatNotificationsPort notifications;
    private final Clock clock;

    SendPhotoMessageService(LoadConversationPort loadConversation, ChatPhotosPort photos, SaveMessagePort saveMessage,
                            MarkReadPort markRead, MessageEventsPort events, ChatNotificationsPort notifications, Clock clock) {
        this.loadConversation = loadConversation;
        this.photos = photos;
        this.saveMessage = saveMessage;
        this.markRead = markRead;
        this.events = events;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public MessageView send(UUID senderId, ConversationId conversationId, UUID photoId, String caption) {
        Conversation conversation = loadConversation.findById(conversationId).orElseThrow(ConversationNotFoundException::new);
        conversation.requireParticipant(senderId);

        // Solo se puede enviar una foto propia: así nadie reparte por el chat fotos de otras personas.
        if (!photos.isActivePhotoOwnedBy(photoId, senderId)) {
            throw new AttachmentNotAvailableException();
        }

        Message message = saveMessage.save(Message.attachPhoto(conversationId, senderId, photoId, caption, clock.instant()));
        markRead.markRead(conversationId, senderId, message.createdAt());
        MessageView view = new MessageView(message, photos.linkFor(photoId));
        events.messageSent(conversation.participants(), view);
        conversation.participants().stream().filter(p -> !p.equals(senderId))
                .forEach(p -> notifications.newMessage(p, conversationId.value(), senderId, true));
        return view;
    }
}
