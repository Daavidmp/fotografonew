package com.photographynow.notifications.application;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Una notificación de la bandeja. {@code readAt} es null mientras no se lea; {@code body} puede ser null. */
public record NotificationView(UUID id, UUID userId, String type, String title, String body, Map<String, String> data,
                               Instant readAt, Instant createdAt) {
}
