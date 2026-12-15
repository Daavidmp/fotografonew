package com.photographynow.chat.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Fila de {@code messages}. Una restricción de la tabla exige que un mensaje {@code TEXT} tenga texto y que uno
 * {@code IMAGE} tenga foto; el texto de una imagen es su pie y puede faltar.
 */
@Entity
@Table(name = "messages")
class MessageJpaEntity {

    @Id
    UUID id;

    @Column(name = "conversation_id", nullable = false)
    UUID conversationId;

    @Column(name = "sender_id", nullable = false)
    UUID senderId;

    /** {@code TEXT} o {@code IMAGE}. */
    @Column(nullable = false)
    String kind;

    @Column
    String body;

    @Column(name = "photo_id")
    UUID photoId;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    protected MessageJpaEntity() {
        // lo exige JPA
    }
}
