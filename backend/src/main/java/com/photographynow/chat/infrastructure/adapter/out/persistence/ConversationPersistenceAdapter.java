package com.photographynow.chat.infrastructure.adapter.out.persistence;

import com.photographynow.chat.application.port.out.LoadConversationPort;
import com.photographynow.chat.application.port.out.MarkReadPort;
import com.photographynow.chat.application.port.out.SaveConversationPort;
import com.photographynow.chat.domain.Conversation;
import com.photographynow.chat.domain.ConversationId;
import com.photographynow.chat.domain.ConversationKind;
import com.photographynow.chat.domain.DirectConversationAlreadyExistsException;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Implementa los puertos de conversaciones con JPA sobre PostgreSQL. */
@Component
class ConversationPersistenceAdapter implements LoadConversationPort, SaveConversationPort, MarkReadPort {

    /** Nombre del índice único de V10__direct_conversations.sql. */
    private static final String DIRECT_KEY_UNIQUE_INDEX = "uq_conversations_direct_key";

    private final ConversationJpaRepository conversations;
    private final ParticipantJpaRepository participants;
    private final TransactionTemplate transaction;

    ConversationPersistenceAdapter(ConversationJpaRepository conversations, ParticipantJpaRepository participants,
                                   TransactionTemplate transaction) {
        this.conversations = conversations;
        this.participants = participants;
        this.transaction = transaction;
    }

    @Override
    public Optional<Conversation> findById(ConversationId id) {
        return conversations.findById(id.value()).map(this::toDomain);
    }

    @Override
    public Optional<Conversation> findByCorrectionId(UUID correctionId) {
        return conversations.findByCorrectionId(correctionId).map(this::toDomain);
    }

    @Override
    public Optional<Conversation> findDirectBetween(UUID one, UUID other) {
        return conversations.findByDirectKey(Conversation.directKey(one, other)).map(this::toDomain);
    }

    @Override
    public Conversation save(Conversation conversation) {
        try {
            // Conversación y participantes en una sola transacción (si ya hay una abierta, se une a ella).
            // El try está FUERA: la traducción del error tiene que hacerse cuando la transacción ya ha terminado.
            transaction.executeWithoutResult(status -> insert(conversation));
            return conversation;
        } catch (DataIntegrityViolationException e) {
            if (conversation.kind() == ConversationKind.DIRECT && violatesDirectKey(e)) {
                throw new DirectConversationAlreadyExistsException();
            }
            throw e;
        }
    }

    @Override
    public void markRead(ConversationId conversationId, UUID userId, Instant at) {
        participants.advanceLastRead(conversationId.value(), userId, at);
    }

    private void insert(Conversation conversation) {
        ConversationJpaEntity entity = new ConversationJpaEntity();
        entity.id = conversation.id().value();
        entity.kind = conversation.kind().name();
        entity.correctionId = conversation.correctionId();
        entity.createdAt = conversation.createdAt();
        if (conversation.kind() == ConversationKind.DIRECT) {
            Iterator<UUID> people = conversation.participants().iterator();
            entity.directKey = Conversation.directKey(people.next(), people.next());
        }
        conversations.saveAndFlush(entity);   // primero la conversación: los participantes dependen de ella
        conversation.participants().forEach(user -> participants.save(new ParticipantJpaEntity(entity.id, user)));
        participants.flush();
    }

    private static boolean violatesDirectKey(DataIntegrityViolationException e) {
        return e.getCause() instanceof ConstraintViolationException violation
                && DIRECT_KEY_UNIQUE_INDEX.equals(violation.getConstraintName());
    }

    private Conversation toDomain(ConversationJpaEntity e) {
        Set<UUID> users = new LinkedHashSet<>();
        participants.findByConversationId(e.id).forEach(p -> users.add(p.userId));
        return Conversation.restore(new ConversationId(e.id), ConversationKind.valueOf(e.kind), e.correctionId, users, e.createdAt);
    }
}
