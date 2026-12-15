package com.photographynow.lessons.domain;

/** Los datos de la clase (o de lo que se hace con ella) no cumplen las reglas. */
public class InvalidLessonException extends RuntimeException {

    public InvalidLessonException(String message) {
        super(message);
    }
}
