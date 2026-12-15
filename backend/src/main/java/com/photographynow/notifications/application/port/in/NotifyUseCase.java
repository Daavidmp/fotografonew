package com.photographynow.notifications.application.port.in;

import java.util.Map;
import java.util.UUID;

/** Puerto público que usan los demás contextos para avisar a una persona. */
public interface NotifyUseCase {

    /**
     * Guarda la notificación en la bandeja y, si hay dispositivos registrados, intenta el push tras confirmar la
     * transacción. Nunca lanza: una petición inválida se ignora con un log y un fallo del push no deshace nada.
     */
    void send(NotificationRequest request);

    /**
     * @param data ids para abrir la pantalla correcta; null equivale a vacío
     */
    record NotificationRequest(UUID userId, String type, String title, String body, Map<String, String> data) {
    }
}
