package com.photographynow.notifications.application.service;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.port.in.NotifyUseCase;
import com.photographynow.notifications.application.port.out.DeviceTokenStorePort;
import com.photographynow.notifications.application.port.out.NotificationStorePort;
import com.photographynow.notifications.application.port.out.PushGatewayPort;
import com.photographynow.notifications.domain.NotificationDraft;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Guarda la notificación y dispara el push tras confirmar la transacción. Este método jamás lanza: una excepción que
 * saliera de aquí marcaría como "solo rollback" la transacción de quien llama aunque la capture. Por eso todo
 * fallo se captura y se registra en el log.
 */
@Service
@Transactional
class NotifyService implements NotifyUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotifyService.class);

    private final NotificationStorePort notifications;
    private final DeviceTokenStorePort devices;
    private final PushGatewayPort push;
    private final Clock clock;

    NotifyService(NotificationStorePort notifications, DeviceTokenStorePort devices, PushGatewayPort push, Clock clock) {
        this.notifications = notifications;
        this.devices = devices;
        this.push = push;
        this.clock = clock;
    }

    @Override
    public void send(NotificationRequest request) {
        try {
            if (request == null) {
                log.warn("Notificación ignorada: petición nula");
                return;
            }
            Optional<NotificationDraft> draft = NotificationDraft.of(request.userId(), request.type(), request.title(),
                    request.body(), request.data());
            if (draft.isEmpty()) {
                log.warn("Notificación ignorada: falta el usuario o el título (tipo {})", request.type());
                return;
            }
            NotificationDraft d = draft.get();
            NotificationView view = new NotificationView(UUID.randomUUID(), d.userId(), d.type(), d.title(), d.body(),
                    d.data(), null, clock.instant());
            notifications.save(view);
            List<DeviceTokenView> targets = devices.findByUser(d.userId());
            if (!targets.isEmpty()) {
                pushAfterCommit(targets, view);
            }
        } catch (RuntimeException e) {
            log.warn("No se pudo guardar la notificación", e);
        }
    }

    private void pushAfterCommit(List<DeviceTokenView> targets, NotificationView view) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    pushAll(targets, view);
                }
            });
        } else {
            pushAll(targets, view);
        }
    }

    private void pushAll(List<DeviceTokenView> targets, NotificationView view) {
        for (DeviceTokenView device : targets) {
            try {
                push.push(device, view);
            } catch (RuntimeException e) {
                log.warn("Falló el push a un dispositivo {} del usuario {}", device.platform(), device.userId(), e);   // el aviso ya está en la bandeja
            }
        }
    }
}
