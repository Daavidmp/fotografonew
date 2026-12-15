package com.photographynow.notifications.domain;

/** La notificación no existe o no es de quien la pide (se responde igual, para no revelar nada). */
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException() {
        super("La notificación no existe");
    }
}
