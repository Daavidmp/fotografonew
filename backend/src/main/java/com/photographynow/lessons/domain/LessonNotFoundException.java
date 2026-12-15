package com.photographynow.lessons.domain;

/** No existe, o no debe revelarse (borrador ajeno, clase archivada para una alumna...). */
public class LessonNotFoundException extends RuntimeException {

    public LessonNotFoundException() {
        super("No existe esa clase");
    }
}
