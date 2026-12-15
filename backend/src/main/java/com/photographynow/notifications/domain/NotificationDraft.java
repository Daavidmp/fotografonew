package com.photographynow.notifications.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Notificación ya normalizada y lista para guardarse. Se construye con {@link #of}: una petición inválida (sin
 * usuario o sin título) no produce borrador, y lo demás se corrige (recortes, datos nulos fuera) en vez de fallar,
 * porque quien notifica no debe verse afectado nunca.
 */
public record NotificationDraft(UUID userId, String type, String title, String body, Map<String, String> data) {

    public static final int MAX_TYPE = 40;
    public static final int MAX_TITLE = 120;
    public static final String DEFAULT_TYPE = "GENERAL";

    public static Optional<NotificationDraft> of(UUID userId, String type, String title, String body, Map<String, String> data) {
        if (userId == null || title == null || title.isBlank()) {
            return Optional.empty();
        }
        String cleanType = type == null || type.isBlank() ? DEFAULT_TYPE : cut(type.strip(), MAX_TYPE);
        String cleanBody = body == null || body.isBlank() ? null : body.strip();
        Map<String, String> cleanData = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((k, v) -> {
                if (k != null && v != null) {
                    cleanData.put(k, v);
                }
            });
        }
        return Optional.of(new NotificationDraft(userId, cleanType, cut(title.strip(), MAX_TITLE), cleanBody,
                Map.copyOf(cleanData)));
    }

    /** Recorta sin partir un par sustituto (emoji) por la mitad. */
    private static String cut(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        int end = max;
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }
}
