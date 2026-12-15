package com.photographynow.notifications.application.service;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import com.photographynow.notifications.application.port.out.DeviceTokenStorePort;
import com.photographynow.notifications.application.port.out.NotificationStorePort;
import com.photographynow.notifications.application.port.out.PushGatewayPort;
import com.photographynow.notifications.domain.DeviceRegistration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Piezas en memoria compartidas por los tests de los casos de uso de notificaciones. */
class NotificationsTestKit {

    static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    static Clock clock() {
        return Clock.fixed(START, ZoneOffset.UTC);
    }

    static class FakeNotifications implements NotificationStorePort {
        final List<NotificationView> saved = new ArrayList<>();
        boolean failOnSave;

        @Override
        public void save(NotificationView notification) {
            if (failOnSave) {
                throw new IllegalStateException("base de datos caída");
            }
            saved.add(notification);
        }

        @Override
        public List<NotificationView> findByUser(UUID userId, boolean unreadOnly, Paging paging) {
            return saved.stream().filter(n -> n.userId().equals(userId) && (!unreadOnly || n.readAt() == null))
                    .sorted(Comparator.comparing(NotificationView::createdAt).reversed()).toList();
        }

        @Override
        public long countUnread(UUID userId) {
            return saved.stream().filter(n -> n.userId().equals(userId) && n.readAt() == null).count();
        }

        @Override
        public boolean markRead(UUID userId, UUID notificationId, Instant at) {
            for (int i = 0; i < saved.size(); i++) {
                NotificationView n = saved.get(i);
                if (n.id().equals(notificationId) && n.userId().equals(userId)) {
                    if (n.readAt() == null) {
                        saved.set(i, new NotificationView(n.id(), n.userId(), n.type(), n.title(), n.body(), n.data(), at, n.createdAt()));
                    }
                    return true;
                }
            }
            return false;
        }

        @Override
        public void markAllRead(UUID userId, Instant at) {
            saved.stream().filter(n -> n.userId().equals(userId)).map(NotificationView::id).toList()
                    .forEach(id -> markRead(userId, id, at));
        }
    }

    static class FakeDevices implements DeviceTokenStorePort {
        final List<DeviceTokenView> tokens = new ArrayList<>();   // el último es el más reciente

        @Override
        public void register(DeviceRegistration r, Instant now, int maxPerUser) {
            tokens.removeIf(t -> t.token().equals(r.token()));
            tokens.add(new DeviceTokenView(UUID.randomUUID(), r.userId(), r.platform(), r.token()));
            List<DeviceTokenView> mine = tokens.stream().filter(t -> t.userId().equals(r.userId())).toList();
            mine.stream().limit(Math.max(0, mine.size() - maxPerUser)).forEach(tokens::remove);
        }

        @Override
        public void remove(UUID userId, String token) {
            tokens.removeIf(t -> t.userId().equals(userId) && t.token().equals(token));
        }

        @Override
        public List<DeviceTokenView> findByUser(UUID userId) {
            return tokens.stream().filter(t -> t.userId().equals(userId)).toList();
        }
    }

    static class FakePush implements PushGatewayPort {
        final List<UUID> notificationIds = new ArrayList<>();
        final List<String> tokens = new ArrayList<>();
        boolean fail;

        @Override
        public void push(DeviceTokenView device, NotificationView notification) {
            tokens.add(device.token());
            notificationIds.add(notification.id());
            if (fail) {
                throw new IllegalStateException("FCM no responde");
            }
        }
    }
}
