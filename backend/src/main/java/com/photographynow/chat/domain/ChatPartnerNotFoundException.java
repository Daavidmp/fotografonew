package com.photographynow.chat.domain;

/** La persona con la que se quiere hablar no existe o su cuenta no está activa. */
public class ChatPartnerNotFoundException extends RuntimeException {

    public ChatPartnerNotFoundException() {
        super("No se puede abrir un chat con esa persona");
    }
}
