package com.photographynow.chat.application.port.out;

import com.photographynow.chat.application.MessageView;
import java.util.Collection;
import java.util.UUID;

/**
 * Avisa en tiempo real a las personas conectadas de que hay un mensaje nuevo. Es un "aviso", no la fuente de
 * verdad: el mensaje ya está guardado y quien no esté conectado lo leerá por la API de siempre. Por eso una
 * implementación nunca debe hacer fallar el envío.
 */
public interface MessageEventsPort {

    void messageSent(Collection<UUID> recipients, MessageView message);
}
