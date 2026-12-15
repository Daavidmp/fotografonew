package com.photographynow.chat.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Conversación entre dos personas. Puede ser la de una corrección (se abre al aceptarla) o una directa
 * (la abre quien quiera, cuando quiera). A las personas y a la corrección las referencia por {@code UUID}:
 * este contexto no conoce a los otros.
 */
public final class Conversation {

    private final ConversationId id;
    private final ConversationKind kind;
    private final UUID correctionId;       // solo en las de corrección; null en las directas
    private final Set<UUID> participants;
    private final Instant createdAt;

    private Conversation(ConversationId id, ConversationKind kind, UUID correctionId, Set<UUID> participants, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.kind = Objects.requireNonNull(kind);
        this.correctionId = correctionId;
        this.participants = Collections.unmodifiableSet(new LinkedHashSet<>(participants));
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /** La conversación de una corrección: la alumna y su corrector, dos personas distintas. */
    public static Conversation openForCorrection(UUID correctionId, UUID studentId, UUID correctorId, Instant now) {
        Objects.requireNonNull(correctionId);
        return new Conversation(ConversationId.generate(), ConversationKind.CORRECTION, correctionId, pair(studentId, correctorId), now);
    }

    /** Una conversación directa entre dos personas distintas. */
    public static Conversation openDirect(UUID one, UUID other, Instant now) {
        return new Conversation(ConversationId.generate(), ConversationKind.DIRECT, null, pair(one, other), now);
    }

    public static Conversation restore(ConversationId id, ConversationKind kind, UUID correctionId,
                                       Set<UUID> participants, Instant createdAt) {
        return new Conversation(id, kind, correctionId, participants, createdAt);
    }

    /**
     * Identifica a una pareja de personas sin importar el orden ("el menor id : el mayor"). Sirve para que no haya
     * dos chats directos entre las mismas dos personas.
     */
    public static String directKey(UUID one, UUID other) {
        return one.compareTo(other) <= 0 ? one + ":" + other : other + ":" + one;
    }

    public boolean hasParticipant(UUID userId) {
        return participants.contains(userId);
    }

    /** Si no participa, es como si la conversación no existiera. */
    public void requireParticipant(UUID userId) {
        if (!hasParticipant(userId)) {
            throw new ConversationNotFoundException();
        }
    }

    private static Set<UUID> pair(UUID one, UUID other) {
        if (one.equals(other)) {
            throw new InvalidConversationException("Una conversación necesita dos personas distintas");
        }
        Set<UUID> both = new LinkedHashSet<>();
        both.add(one);
        both.add(other);
        return both;
    }

    public ConversationId id() { return id; }
    public ConversationKind kind() { return kind; }
    /** El id de la corrección, o {@code null} si es una conversación directa. */
    public UUID correctionId() { return correctionId; }
    public Set<UUID> participants() { return participants; }
    public Instant createdAt() { return createdAt; }
}
