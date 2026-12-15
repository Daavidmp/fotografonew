package com.photographynow.challenges.domain;

/** La foto no existe, está borrada o no es de quien la envía (no se distingue, para no revelar fotos ajenas). */
public class PhotoNotAvailableException extends RuntimeException {

    public PhotoNotAvailableException() {
        super("La foto no existe o no es tuya");
    }
}
