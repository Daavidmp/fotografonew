package com.photographynow.chat.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Mensaje de una conversación: de texto, o una foto (una captura, por ejemplo) con un texto opcional al pie.
 * La foto se referencia por su {@code UUID}; este contexto no conoce las fotos, solo su identificador.
 */
public final class Message {

    /** Máximo de caracteres del texto. Se cuentan caracteres reales ({@code 👍} es 1), no unidades internas de Java ({@code 👍} es 2). */
    public static final int MAX_BODY_LENGTH = 2000;

    private final MessageId id;
    private final ConversationId conversationId;
    private final UUID senderId;
    private final MessageKind kind;
    private final String body;          // en las imágenes es el pie de foto y puede ser null
    private final UUID photoId;         // solo en las imágenes
    private final Instant createdAt;

    private Message(MessageId id, ConversationId conversationId, UUID senderId, MessageKind kind, String body,
                    UUID photoId, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.conversationId = Objects.requireNonNull(conversationId);
        this.senderId = Objects.requireNonNull(senderId);
        this.kind = Objects.requireNonNull(kind);
        this.body = body;
        this.photoId = photoId;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /** Un mensaje de texto nuevo. Se recorta y no puede quedar vacío ni pasar de {@value #MAX_BODY_LENGTH} caracteres. */
    public static Message write(ConversationId conversationId, UUID senderId, String body, Instant now) {
        if (body == null || body.isBlank()) {
            throw new InvalidMessageException("El mensaje no puede estar vacío");
        }
        return new Message(MessageId.generate(), conversationId, senderId, MessageKind.TEXT, cleanText(body),
                null, microseconds(now));
    }

    /** Un mensaje con una foto. El pie de foto es opcional; si se escribe, sigue las mismas reglas que un texto. */
    public static Message attachPhoto(ConversationId conversationId, UUID senderId, UUID photoId, String caption, Instant now) {
        Objects.requireNonNull(photoId, "La foto es obligatoria");
        String clean = caption == null || caption.isBlank() ? null : cleanText(caption);
        return new Message(MessageId.generate(), conversationId, senderId, MessageKind.IMAGE, clean, photoId, microseconds(now));
    }

    public static Message restore(MessageId id, ConversationId conversationId, UUID senderId, MessageKind kind,
                                  String body, UUID photoId, Instant createdAt) {
        return new Message(id, conversationId, senderId, kind, body, photoId, createdAt);
    }

    private static String cleanText(String text) {
        String clean = text.strip();
        if (clean.codePointCount(0, clean.length()) > MAX_BODY_LENGTH) {
            throw new InvalidMessageException("El mensaje no puede superar los " + MAX_BODY_LENGTH + " caracteres");
        }
        return clean;
    }

    /**
     * PostgreSQL guarda microsegundos: redondeamos aquí para que lo de memoria y lo de la base de datos coincidan
     * (si no, "mensajes posteriores a esta lectura" podría fallar por una diferencia de nanosegundos).
     */
    private static Instant microseconds(Instant instant) {
        return instant.truncatedTo(ChronoUnit.MICROS);
    }

    public MessageId id() { return id; }
    public ConversationId conversationId() { return conversationId; }
    public UUID senderId() { return senderId; }
    public MessageKind kind() { return kind; }
    /** El texto; en un mensaje de imagen es el pie de foto, o {@code null} si no lo tiene. */
    public String body() { return body; }
    /** La foto adjunta, o {@code null} si es un mensaje de texto. */
    public UUID photoId() { return photoId; }
    public Instant createdAt() { return createdAt; }
}
