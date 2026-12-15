package com.photographynow.chat.application.port.out;

import java.util.UUID;

/** Deja un aviso en la bandeja (y push) de quien recibe un mensaje. Nunca debe hacer fallar el envío. */
public interface ChatNotificationsPort {

    void newMessage(UUID recipientId, UUID conversationId, UUID senderId, boolean photo);
}
