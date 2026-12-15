package com.photographynow.chat.infrastructure.adapter.out.persistence;

import com.photographynow.chat.application.MessagePaging;
import com.photographynow.chat.application.port.out.LoadMessagesPort;
import com.photographynow.chat.application.port.out.SaveMessagePort;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.Message;
import com.photographynow.chat.domain.MessageId;
import com.photographynow.chat.domain.MessageKind;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** Implementa los puertos de mensajes con JPA sobre PostgreSQL. */
@Component
class MessagePersistenceAdapter implements SaveMessagePort, LoadMessagesPort {

    private final MessageJpaRepository repository;

    MessagePersistenceAdapter(MessageJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Message save(Message message) {
        MessageJpaEntity entity = new MessageJpaEntity();
        entity.id = message.id().value();
        entity.conversationId = message.conversationId().value();
        entity.senderId = message.senderId();
        entity.kind = message.kind().name();
        entity.body = message.body();
        entity.photoId = message.photoId();
        entity.createdAt = message.createdAt();
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public List<Message> findPage(ConversationId conversationId, MessagePaging paging) {
        PageRequest page = PageRequest.of(0, paging.size());
        Optional<MessageId> before = paging.before();
        if (before.isEmpty()) {
            return repository.findLatest(conversationId.value(), page).stream().map(MessagePersistenceAdapter::toDomain).toList();
        }
        // El cursor debe ser un mensaje de ESTA conversación; si no, no se devuelve nada (y no se filtra nada de otra).
        return repository.findById(before.get().value())
                .filter(cursor -> cursor.conversationId.equals(conversationId.value()))
                .map(cursor -> repository.findBefore(conversationId.value(), cursor.createdAt, cursor.id, page)
                        .stream().map(MessagePersistenceAdapter::toDomain).toList())
                .orElse(List.of());
    }

    private static Message toDomain(MessageJpaEntity e) {
        return Message.restore(new MessageId(e.id), new ConversationId(e.conversationId), e.senderId,
                MessageKind.valueOf(e.kind), e.body, e.photoId, e.createdAt);
    }
}
