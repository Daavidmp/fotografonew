package com.photographynow.chat.application.port.out;

import com.photographynow.chat.domain.Conversation;

public interface SaveConversationPort {

    /**
     * Guarda una conversación nueva con sus participantes.
     *
     * @throws com.photographynow.chat.domain.DirectConversationAlreadyExistsException si es directa y otra petición abrió
     *         el chat entre esas dos personas justo antes
     */
    Conversation save(Conversation conversation);
}
