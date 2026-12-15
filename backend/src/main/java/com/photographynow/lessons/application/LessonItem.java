package com.photographynow.lessons.application;

/** Una fila del listado para una persona concreta: {@code locked} si es premium y ella no lo es. */
public record LessonItem(LessonSummary lesson, boolean locked) {
}
