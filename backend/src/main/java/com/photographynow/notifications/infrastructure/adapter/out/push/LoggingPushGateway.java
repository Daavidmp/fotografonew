package com.photographynow.notifications.infrastructure.adapter.out.push;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.port.out.PushGatewayPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Pasarela de push de desarrollo: solo deja una línea de log de depuración, no envía nada a ningún servicio externo
 * (no hay credenciales de APNs ni de FCM). El adaptador real de FCM/APNs sustituirá a este implementando el mismo
 * {@link PushGatewayPort}. Nunca se escribe el token en el log: es una credencial del dispositivo.
 */
@Component
class LoggingPushGateway implements PushGatewayPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushGateway.class);

    @Override
    public void push(DeviceTokenView device, NotificationView notification) {
        log.debug("Push simulado a {} del usuario {}: notificación {} ({})",
                device.platform(), device.userId(), notification.id(), notification.type());
    }
}
