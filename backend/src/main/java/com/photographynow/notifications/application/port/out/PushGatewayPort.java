package com.photographynow.notifications.application.port.out;

import com.photographynow.notifications.application.DeviceTokenView;
import com.photographynow.notifications.application.NotificationView;

/** Salida hacia el servicio de push (FCM, APNs...). */
public interface PushGatewayPort {

    /** Envía el aviso a un dispositivo. Puede lanzar: quien llama lo captura y sigue con el resto. */
    void push(DeviceTokenView device, NotificationView notification);
}
