package com.photographynow.challenges.domain;

/**
 * Un consejo del reto. La posición es el orden en la lista del reto (empieza en 1), no un campo propio.
 *
 * @param topicCode tema del catálogo común (LIGHT, ISO...) o {@code null} si es un consejo general
 */
public record Tip(String topicCode, String title, String body) {

    public static final int MAX_TITLE = 80;

    public Tip {
        if (title == null || title.isBlank() || title.strip().length() > MAX_TITLE) {
            throw new InvalidChallengeException("El título de un consejo es obligatorio y admite hasta " + MAX_TITLE + " caracteres");
        }
        if (body == null || body.isBlank()) {
            throw new InvalidChallengeException("El texto de un consejo es obligatorio");
        }
        title = title.strip();
        body = body.strip();
        topicCode = topicCode == null || topicCode.isBlank() ? null : topicCode.strip();
    }
}
