package com.photographynow.lessons.domain;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lo que una instructora escribe de una clase: todo lo editable. Se valida al construirlo, así que un
 * {@code LessonContent} que existe es siempre válido. Los capítulos van completos y en orden (posiciones 1..n).
 * El vídeo y la miniatura son URL externas (CDN): aquí solo se comprueba que sean https; no se firma ni se sube nada.
 */
public record LessonContent(String title, String description, Level level, int durationSeconds, String videoUrl,
                            String thumbnailUrl, boolean premiumOnly, Set<String> topics, List<Chapter> chapters) {

    public static final int MAX_TITLE = 160;
    public static final int MAX_DESCRIPTION = 5000;
    public static final int MAX_URL = 2048;
    public static final int MAX_DURATION_SECONDS = 24 * 3600;
    public static final int MAX_TOPICS = 10;
    public static final int MAX_CHAPTERS = 100;
    private static final int MAX_TOPIC_CODE = 30;

    public LessonContent {
        title = requireText(title, "El título", MAX_TITLE);
        description = description == null || description.isBlank() ? null : description.strip();
        if (description != null && description.length() > MAX_DESCRIPTION) {
            throw new InvalidLessonException("La descripción no puede pasar de " + MAX_DESCRIPTION + " caracteres");
        }
        if (level == null) {
            throw new InvalidLessonException("La clase necesita un nivel");
        }
        if (durationSeconds <= 0 || durationSeconds > MAX_DURATION_SECONDS) {
            throw new InvalidLessonException("La duración debe estar entre 1 segundo y 24 horas");
        }
        videoUrl = requireHttps(videoUrl, "El vídeo");
        thumbnailUrl = thumbnailUrl == null || thumbnailUrl.isBlank() ? null : requireHttps(thumbnailUrl, "La miniatura");
        topics = normalizeTopics(topics);
        chapters = checkChapters(chapters, durationSeconds);
    }

    private static String requireText(String value, String what, int max) {
        if (value == null || value.isBlank()) {
            throw new InvalidLessonException(what + " es obligatorio");
        }
        String text = value.strip();
        if (text.length() > max) {
            throw new InvalidLessonException(what + " no puede pasar de " + max + " caracteres");
        }
        return text;
    }

    private static String requireHttps(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new InvalidLessonException(what + " necesita una URL");
        }
        String url = value.strip();
        if (url.length() > MAX_URL) {
            throw new InvalidLessonException("La URL de " + what.toLowerCase() + " es demasiado larga");
        }
        try {
            URI uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                throw new InvalidLessonException("La URL de " + what.toLowerCase() + " debe ser https");
            }
        } catch (IllegalArgumentException e) {
            throw new InvalidLessonException("La URL de " + what.toLowerCase() + " no es válida");
        }
        return url;
    }

    private static Set<String> normalizeTopics(Set<String> raw) {
        if (raw == null) {
            return Set.of();
        }
        Set<String> sorted = new TreeSet<>();
        for (String code : raw) {
            if (code == null || code.isBlank() || code.strip().length() > MAX_TOPIC_CODE) {
                throw new InvalidLessonException("Código de tema no válido");
            }
            sorted.add(code.strip().toUpperCase(java.util.Locale.ROOT));
        }
        if (sorted.size() > MAX_TOPICS) {
            throw new InvalidLessonException("Una clase no puede tener más de " + MAX_TOPICS + " temas");
        }
        return java.util.Collections.unmodifiableSet(sorted);
    }

    private static List<Chapter> checkChapters(List<Chapter> raw, int duration) {
        if (raw == null) {
            return List.of();
        }
        if (raw.size() > MAX_CHAPTERS) {
            throw new InvalidLessonException("Una clase no puede tener más de " + MAX_CHAPTERS + " capítulos");
        }
        List<Chapter> chapters = new ArrayList<>(raw);
        int previousStart = -1;
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            if (chapter == null || chapter.position() != i + 1) {
                throw new InvalidLessonException("Las posiciones de los capítulos deben ser consecutivas desde 1");
            }
            if (chapter.startSeconds() <= previousStart) {
                throw new InvalidLessonException("Los capítulos deben empezar en segundos crecientes");
            }
            if (chapter.startSeconds() >= duration) {
                throw new InvalidLessonException("Un capítulo no puede empezar después del final del vídeo");
            }
            previousStart = chapter.startSeconds();
        }
        return List.copyOf(chapters);
    }
}
