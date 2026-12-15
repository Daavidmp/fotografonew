package com.photographynow.notifications.infrastructure.adapter.in.web;

import com.photographynow.notifications.application.NotificationView;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Una notificación tal como la ve la app; {@code data} sale como objeto JSON. */
record NotificationResponse(UUID id, String type, String title, String body, Map<String, String> data,
                            boolean read, Instant readAt, Instant createdAt) {

    static NotificationResponse from(NotificationView n) {
        return new NotificationResponse(n.id(), n.type(), n.title(), n.body(), n.data(), n.readAt() != null,
                n.readAt(), n.createdAt());
    }
}
