package com.photographynow.lessons.application;

import com.photographynow.lessons.domain.Lesson;

/** El detalle de una clase para una persona: si está bloqueada, la web no debe enseñar el vídeo. */
public record LessonDetail(Lesson lesson, boolean locked, LessonProgress progress, boolean favorite) {
}
