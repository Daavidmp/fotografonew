package com.photographynow.chat.domain;

/**
 * Otra petición abrió el chat directo entre las mismas dos personas justo antes. No llega al usuario: el caso de
 * uso la atrapa y devuelve esa conversación, que es lo que se quería.
 */
public class DirectConversationAlreadyExistsException extends RuntimeException {

    public DirectConversationAlreadyExistsException() {
        super("Ya existe una conversación directa entre estas dos personas");
    }
}
