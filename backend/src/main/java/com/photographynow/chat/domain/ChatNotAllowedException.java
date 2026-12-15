package com.photographynow.chat.domain;

/**
 * Regla de negocio: un chat directo se abre solo si al menos una de las dos personas es del equipo (corrector,
 * instructor o administrador). Así nadie recibe mensajes de desconocidos y la app no se convierte en un chat libre.
 */
public class ChatNotAllowedException extends RuntimeException {

    public ChatNotAllowedException() {
        super("Solo puedes abrir un chat con un corrector, un instructor o un administrador");
    }
}
