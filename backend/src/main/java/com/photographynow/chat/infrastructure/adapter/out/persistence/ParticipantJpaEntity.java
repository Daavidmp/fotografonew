package com.photographynow.chat.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de {@code conversation_participants}: quién está en la conversación y hasta cuándo ha leído. */
@Entity
@Table(name = "conversation_participants")
@IdClass(ParticipantId.class)
class ParticipantJpaEntity {

    @Id
    @Column(name = "conversation_id")
    UUID conversationId;

    @Id
    @Column(name = "user_id")
    UUID userId;

    @Column(name = "last_read_at")
    Instant lastReadAt;

    protected ParticipantJpaEntity() {
        // lo exige JPA
    }

    ParticipantJpaEntity(UUID conversationId, UUID userId) {
        this.conversationId = conversationId;
        this.userId = userId;
    }
}
