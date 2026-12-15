package com.photographynow.challenges.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Un reto de fotografía. En los listados el catálogo no carga los consejos: {@code tips} viene vacío y solo el
 * detalle los trae.
 *
 * @param lessonId clase asociada ("Ver la clase"), opcional; es solo un identificador, las clases son de otro contexto
 */
public record Challenge(UUID id, Content content, ChallengeStatus status, Instant createdAt, Instant updatedAt) {

    /** Tema de los consejos que convierte un reto en "de luz": su envío da la insignia de luz natural. */
    public static final String LIGHT_TOPIC = "LIGHT";

    public Challenge {
        if (id == null || content == null || status == null || createdAt == null || updatedAt == null) {
            throw new IllegalArgumentException("Faltan datos del reto");
        }
    }

    /** Un reto nuevo: nace en borrador. */
    public static Challenge create(Content content, Instant now) {
        return new Challenge(UUID.randomUUID(), content, ChallengeStatus.DRAFT, now, now);
    }

    /** El mismo reto con otro contenido; conserva identidad, estado y fecha de alta. */
    public Challenge edit(Content newContent, Instant now) {
        return new Challenge(id, newContent, status, createdAt, now);
    }

    public boolean isPublished() {
        return status == ChallengeStatus.PUBLISHED;
    }

    /** {@code true} si quien tiene ese nivel todavía no puede resolverlo. */
    public boolean isLockedFor(int level) {
        return content.minLevel() > level;
    }

    /** {@code true} si algún consejo es del tema luz. */
    public boolean hasLightTip() {
        return content.tips().stream().anyMatch(tip -> LIGHT_TOPIC.equals(tip.topicCode()));
    }

    // Atajos para no encadenar content() en todas partes
    public String title() {
        return content.title();
    }

    public int minLevel() {
        return content.minLevel();
    }

    public int xpReward() {
        return content.xpReward();
    }

    /** Lo que se puede editar de un reto, ya validado. */
    public record Content(String title, String description, ChallengeCategory category, int minLevel, int xpReward,
                          Integer estimatedMinutes, String thumbnailUrl, UUID lessonId, List<Tip> tips) {

        public static final int MAX_TITLE = 160;
        public static final int MAX_URL = 500;
        public static final int MAX_TIPS = 20;
        public static final int MAX_LEVEL = 100;
        public static final int MAX_XP = 100_000;
        public static final int MAX_MINUTES = 10_000;

        public Content {
            if (title == null || title.isBlank() || title.strip().length() > MAX_TITLE) {
                throw new InvalidChallengeException("El título es obligatorio y admite hasta " + MAX_TITLE + " caracteres");
            }
            if (description == null || description.isBlank()) {
                throw new InvalidChallengeException("La descripción es obligatoria");
            }
            if (category == null) {
                throw new InvalidChallengeException("La categoría es obligatoria");
            }
            if (minLevel < 1 || minLevel > MAX_LEVEL) {
                throw new InvalidChallengeException("El nivel mínimo debe estar entre 1 y " + MAX_LEVEL);
            }
            if (xpReward < 0 || xpReward > MAX_XP) {
                throw new InvalidChallengeException("La recompensa de XP debe estar entre 0 y " + MAX_XP);
            }
            if (estimatedMinutes != null && (estimatedMinutes < 1 || estimatedMinutes > MAX_MINUTES)) {
                throw new InvalidChallengeException("Los minutos estimados deben estar entre 1 y " + MAX_MINUTES);
            }
            thumbnailUrl = thumbnailUrl == null || thumbnailUrl.isBlank() ? null : thumbnailUrl.strip();
            if (thumbnailUrl != null && (thumbnailUrl.length() > MAX_URL || !thumbnailUrl.startsWith("https://"))) {
                throw new InvalidChallengeException("La miniatura debe ser una URL https de hasta " + MAX_URL + " caracteres");
            }
            tips = tips == null ? List.of() : List.copyOf(tips);
            if (tips.size() > MAX_TIPS) {
                throw new InvalidChallengeException("Un reto admite hasta " + MAX_TIPS + " consejos");
            }
            title = title.strip();
            description = description.strip();
        }
    }
}
