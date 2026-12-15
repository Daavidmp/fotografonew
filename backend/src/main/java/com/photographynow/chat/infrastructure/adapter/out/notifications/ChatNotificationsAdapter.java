package com.photographynow.chat.infrastructure.adapter.out.notifications;

import com.photographynow.chat.application.port.out.ChatNotificationsPort;
import com.photographynow.notifications.application.port.in.NotifyUseCase;
import com.photographynow.notifications.application.port.in.NotifyUseCase.NotificationRequest;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Puente hacia notificaciones, solo por su puerto público. El texto del mensaje no viaja en el aviso (privacidad en pantallas bloqueadas). */
@Component("chatNotificationsAdapter")
class ChatNotificationsAdapter implements ChatNotificationsPort {

    private static final Logger log = LoggerFactory.getLogger(ChatNotificationsAdapter.class);

    private final NotifyUseCase notify;

    ChatNotificationsAdapter(NotifyUseCase notify) {
        this.notify = notify;
    }

    @Override
    public void newMessage(UUID recipientId, UUID conversationId, UUID senderId, boolean photo) {
        try {
            notify.send(new NotificationRequest(recipientId, "NEW_MESSAGE",
                    photo ? "Te han enviado una foto" : "Tienes un mensaje nuevo", null,
                    Map.of("conversationId", conversationId.toString(), "senderId", senderId.toString())));
        } catch (RuntimeException e) {
            log.warn("No se pudo notificar un mensaje nuevo a {}", recipientId, e);
        }
    }
}
