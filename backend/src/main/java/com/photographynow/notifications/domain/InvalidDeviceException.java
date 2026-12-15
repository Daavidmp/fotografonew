package com.photographynow.notifications.domain;

/** El registro de dispositivo incumple una regla (token vacío, demasiado largo, sin plataforma...). */
public class InvalidDeviceException extends RuntimeException {

    public InvalidDeviceException(String message) {
        super(message);
    }
}
