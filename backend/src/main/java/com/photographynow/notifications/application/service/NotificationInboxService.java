package com.photographynow.notifications.application.service;

import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import com.photographynow.notifications.application.port.in.MarkNotificationsReadUseCase;
import com.photographynow.notifications.application.port.in.ReadNotificationsUseCase;
import com.photographynow.notifications.application.port.out.NotificationStorePort;
import com.photographynow.notifications.domain.NotificationNotFoundException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Leer la bandeja y marcarla como leída. */
@Service
@Transactional
class NotificationInboxService implements ReadNotificationsUseCase, MarkNotificationsReadUseCase {

    private final NotificationStorePort notifications;
    private final Clock clock;

    NotificationInboxService(NotificationStorePort notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationView> list(UUID userId, boolean unreadOnly, Paging paging) {
        return notifications.findByUser(userId, unreadOnly, paging);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notifications.countUnread(userId);
    }

    @Override
    public void markRead(UUID userId, UUID notificationId) {
        if (!notifications.markRead(userId, notificationId, clock.instant())) {
            throw new NotificationNotFoundException();
        }
    }

    @Override
    public void markAllRead(UUID userId) {
        notifications.markAllRead(userId, clock.instant());
    }
}
