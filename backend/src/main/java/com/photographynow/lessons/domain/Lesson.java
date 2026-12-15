package com.photographynow.lessons.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Una clase grabada. Inmutable: cada cambio devuelve otra instancia. El paso a publicada y archivada lo hace
 * la base de datos con un UPDATE condicional (atómico); aquí solo viven las reglas puras.
 */
public record Lesson(UUID id, UUID instructorId, LessonContent content, LessonStatus status,
                     Instant publishedAt, Instant createdAt, Instant updatedAt) {

    /** XP fijo que da completar una clase. */
    public static final int COMPLETION_XP = 100;

    public Lesson {
        Objects.requireNonNull(id);
        Objects.requireNonNull(instructorId);
        Objects.requireNonNull(content);
        Objects.requireNonNull(status);
    }

    public static Lesson draft(UUID instructorId, LessonContent content, Instant now) {
        return new Lesson(UUID.randomUUID(), instructorId, content, LessonStatus.DRAFT, null, now, now);
    }

    /** Solo la autora o una administradora gestionan la clase. */
    public boolean isManageableBy(UUID userId, boolean admin) {
        return admin || instructorId.equals(userId);
    }

    public boolean isPublished() {
        return status == LessonStatus.PUBLISHED;
    }

    /** Se muestra con candado a quien no es premium. */
    public boolean premiumOnly() {
        return content.premiumOnly();
    }

    /** Edición completa. Una archivada no se edita y una publicada no puede quedarse sin temas. */
    public Lesson edited(LessonContent newContent, Instant now) {
        if (status == LessonStatus.ARCHIVED) {
            throw new LessonNotEditableException("Una clase archivada no se puede editar");
        }
        if (status == LessonStatus.PUBLISHED && newContent.topics().isEmpty()) {
            throw new InvalidLessonException("Una clase publicada necesita al menos un tema");
        }
        return new Lesson(id, instructorId, newContent, status, publishedAt, createdAt, now);
    }

    /**
     * Regla de publicación: título, vídeo y duración ya los garantiza el contenido; falta al menos un tema.
     * Una archivada no vuelve a publicarse.
     */
    public void ensurePublishable() {
        if (status == LessonStatus.ARCHIVED) {
            throw new LessonNotEditableException("Una clase archivada no se puede publicar");
        }
        if (content.topics().isEmpty()) {
            throw new InvalidLessonException("Para publicar la clase necesita al menos un tema");
        }
    }
}
