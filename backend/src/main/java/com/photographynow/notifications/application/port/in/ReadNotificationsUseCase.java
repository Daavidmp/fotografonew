package com.photographynow.notifications.application.port.in;

import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import java.util.List;
import java.util.UUID;

/** La bandeja de quien pregunta, la más reciente primero. */
public interface ReadNotificationsUseCase {

    List<NotificationView> list(UUID userId, boolean unreadOnly, Paging paging);

    long unreadCount(UUID userId);
}
