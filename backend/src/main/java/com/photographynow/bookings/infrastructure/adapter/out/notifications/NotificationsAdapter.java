package com.photographynow.bookings.infrastructure.adapter.out.notifications;

import com.photographynow.bookings.application.port.out.BookingNotificationsPort;
import com.photographynow.notifications.application.port.in.NotifyUseCase;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Único punto donde las reservas tocan el contexto de notificaciones, y solo a través de su puerto público
 * ({@link NotifyUseCase}).
 */
@Component("bookingsNotificationsAdapter")
class NotificationsAdapter implements BookingNotificationsPort {

    private static final Logger log = LoggerFactory.getLogger(NotificationsAdapter.class);

    private final NotifyUseCase notify;

    NotificationsAdapter(NotifyUseCase notify) {
        this.notify = notify;
    }

    @Override
    public void send(UUID userId, String type, String title, String body, UUID bookingId) {
        try {
            notify.send(new NotifyUseCase.NotificationRequest(userId, type, title, body,
                    Map.of("bookingId", bookingId.toString())));
        } catch (RuntimeException e) {
            log.warn("No se pudo enviar el aviso {} de la reserva {}", type, bookingId, e);
        }
    }
}
