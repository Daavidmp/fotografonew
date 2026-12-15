package com.photographynow.chat.infrastructure.adapter.out.persistence;

import java.io.Serializable;
import java.util.UUID;

/** Clave compuesta de {@code conversation_participants}: (conversación, usuario). */
record ParticipantId(UUID conversationId, UUID userId) implements Serializable {
}
