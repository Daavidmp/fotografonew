package com.photographynow.progress.infrastructure.adapter.out.notifications;

import com.photographynow.notifications.application.port.in.NotifyUseCase;
import com.photographynow.progress.application.port.out.ProgressNotifierPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.Level;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Traduce los avisos de progreso al puerto público de notificaciones. Nunca propaga errores. */
@Component
class ProgressNotificationsAdapter implements ProgressNotifierPort {

    private static final Logger log = LoggerFactory.getLogger(ProgressNotificationsAdapter.class);

    private final NotifyUseCase notify;

    ProgressNotificationsAdapter(NotifyUseCase notify) {
        this.notify = notify;
    }

    @Override
    public void badgeAwarded(UUID userId, Badge badge) {
        send(new NotifyUseCase.NotificationRequest(userId, "BADGE_AWARDED", "Nueva insignia: " + badge.name(),
                badge.description(), Map.of("badgeCode", badge.code())));
    }

    @Override
    public void levelUp(UUID userId, Level level) {
        send(new NotifyUseCase.NotificationRequest(userId, "LEVEL_UP", "¡Has subido de nivel!",
                "Ahora eres nivel " + level.number() + ": " + level.name(), Map.of("level", String.valueOf(level.number()))));
    }

    private void send(NotifyUseCase.NotificationRequest request) {
        try {
            notify.send(request);
        } catch (RuntimeException e) {
            log.warn("No se pudo enviar la notificación {}", request.type(), e);
        }
    }
}
