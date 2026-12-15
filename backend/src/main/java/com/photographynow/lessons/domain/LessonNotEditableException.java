package com.photographynow.lessons.domain;

/** La clase está archivada (o no está en un estado que permita la operación). */
public class LessonNotEditableException extends RuntimeException {

    public LessonNotEditableException(String message) {
        super(message);
    }
}
