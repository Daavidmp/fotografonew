package com.photographynow.lessons.domain;

/** La clase es solo para suscriptoras premium y la persona no lo es. */
public class LessonLockedException extends RuntimeException {

    public LessonLockedException() {
        super("Esta clase es solo para suscriptoras premium");
    }
}
