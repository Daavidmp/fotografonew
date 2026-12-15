package com.photographynow.chat.infrastructure.adapter.in.web;

import com.photographynow.chat.application.MessageView;
import com.photographynow.chat.application.PhotoLink;
import com.photographynow.chat.domain.Message;
import com.photographynow.chat.domain.MessageKind;
import java.time.Instant;

/**
 * Un mensaje. En los de imagen, {@code body} es el pie de foto (puede ser {@code null}) y {@code photo} el enlace
 * temporal a la imagen: es {@code null} si quien la envió la borró después, o en las listas de chats, donde solo
 * se muestra el último mensaje sin enlace.
 */
record MessageResponse(String id, String conversationId, String senderId, MessageKind kind, String body,
                       PhotoResponse photo, Instant createdAt) {

    record PhotoResponse(String id, String url, Instant expiresAt) {
    }

    static MessageResponse from(Message m) {
        return of(m, null);
    }

    static MessageResponse from(MessageView view) {
        return of(view.message(), view.photo().orElse(null));
    }

    private static MessageResponse of(Message m, PhotoLink link) {
        PhotoResponse photo = link == null || m.photoId() == null ? null : new PhotoResponse(m.photoId().toString(), link.url(), link.expiresAt());
        return new MessageResponse(m.id().toString(), m.conversationId().toString(), m.senderId().toString(),
                m.kind(), m.body(), photo, m.createdAt());
    }
}
