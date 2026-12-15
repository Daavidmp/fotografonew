package com.photographynow.chat.domain;

/**
 * No existe, o existe pero quien pregunta no participa en ella. Se responde igual en ambos casos para no revelar
 * qué conversaciones hay.
 */
public class ConversationNotFoundException extends RuntimeException {

    public ConversationNotFoundException() {
        super("No existe la conversación");
    }
}
