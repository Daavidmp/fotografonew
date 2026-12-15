package com.photographynow.corrections.infrastructure.adapter.out.notifications;

import com.photographynow.corrections.application.port.out.CorrectionNotificationsPort;
import com.photographynow.notifications.application.port.in.NotifyUseCase;
import com.photographynow.notifications.application.port.in.NotifyUseCase.NotificationRequest;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Puente hacia notificaciones, solo por su puerto público. */
@Component("correctionsNotificationsAdapter")
class CorrectionNotificationsAdapter implements CorrectionNotificationsPort {

    private static final Logger log = LoggerFactory.getLogger(CorrectionNotificationsAdapter.class);

    private final NotifyUseCase notify;

    CorrectionNotificationsAdapter(NotifyUseCase notify) {
        this.notify = notify;
    }

    @Override
    public void accepted(UUID studentId, UUID correctionId) {
        send(studentId, "CORRECTION_ACCEPTED", "Un corrector ha cogido tu foto", correctionId);
    }

    @Override
    public void completed(UUID studentId, UUID correctionId) {
        send(studentId, "CORRECTION_READY", "Tu corrección está lista", correctionId);
    }

    private void send(UUID studentId, String type, String title, UUID correctionId) {
        try {
            notify.send(new NotificationRequest(studentId, type, title, null, Map.of("correctionId", correctionId.toString())));
        } catch (RuntimeException e) {
            log.warn("No se pudo notificar {} a {}", type, studentId, e);
        }
    }
}
