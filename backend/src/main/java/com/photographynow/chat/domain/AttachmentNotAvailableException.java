package com.photographynow.chat.domain;

/** La foto que se quiere adjuntar no existe, está borrada o no es de quien la envía. */
public class AttachmentNotAvailableException extends RuntimeException {

    public AttachmentNotAvailableException() {
        super("La foto no existe o no es tuya");
    }
}
