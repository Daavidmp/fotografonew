package com.photographynow.lessons.domain;

/** Un capítulo del vídeo: empieza en {@code startSeconds}. La posición cuenta desde 1. */
public record Chapter(int position, String title, int startSeconds) {

    public static final int MAX_TITLE = 160;

    public Chapter {
        if (position < 1) {
            throw new InvalidLessonException("La posición de un capítulo empieza en 1");
        }
        if (title == null || title.isBlank()) {
            throw new InvalidLessonException("Cada capítulo necesita un título");
        }
        title = title.strip();
        if (title.length() > MAX_TITLE) {
            throw new InvalidLessonException("El título de un capítulo no puede pasar de " + MAX_TITLE + " caracteres");
        }
        if (startSeconds < 0) {
            throw new InvalidLessonException("El inicio de un capítulo no puede ser negativo");
        }
    }
}
