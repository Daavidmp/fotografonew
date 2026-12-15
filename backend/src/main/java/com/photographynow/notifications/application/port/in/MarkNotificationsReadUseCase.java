package com.photographynow.notifications.application.port.in;

import java.util.UUID;

/** Marcar como leídas. Es idempotente: repetirlo no cambia nada ni falla. */
public interface MarkNotificationsReadUseCase {

    /** @throws com.photographynow.notifications.domain.NotificationNotFoundException si no existe o no es de {@code userId} */
    void markRead(UUID userId, UUID notificationId);

    void markAllRead(UUID userId);
}
