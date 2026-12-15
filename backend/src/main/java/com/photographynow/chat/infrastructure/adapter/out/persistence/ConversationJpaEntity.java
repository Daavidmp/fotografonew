package com.photographynow.chat.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de {@code conversations}. Los participantes viven en su propia tabla ({@link ParticipantJpaEntity}). */
@Entity
@Table(name = "conversations")
class ConversationJpaEntity {

    @Id
    UUID id;

    /** {@code CORRECTION} o {@code DIRECT}. */
    @Column(nullable = false)
    String kind;

    /** Solo en las conversaciones de una corrección. */
    @Column(name = "correction_id")
    UUID correctionId;

    /** Solo en las directas: identifica a la pareja de personas; un índice único impide duplicar el chat. */
    @Column(name = "direct_key")
    String directKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    protected ConversationJpaEntity() {
        // lo exige JPA
    }
}
