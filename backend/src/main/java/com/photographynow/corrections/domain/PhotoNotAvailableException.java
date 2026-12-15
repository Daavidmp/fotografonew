package com.photographynow.corrections.domain;

/** La foto indicada no existe, está borrada o no es de quien la pide. */
public class PhotoNotAvailableException extends RuntimeException {

    public PhotoNotAvailableException() {
        super("La foto no existe o no es tuya");
    }
}
