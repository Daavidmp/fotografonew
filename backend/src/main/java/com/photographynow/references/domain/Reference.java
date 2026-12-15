package com.photographynow.references.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Una imagen de referencia para recrear. En los listados las guías no se cargan ({@code guides} vacío); solo
 * el detalle las trae.
 */
public record Reference(UUID id, Content content, ReferenceStatus status, Instant createdAt) {

    public Reference {
        if (id == null || content == null || status == null || createdAt == null) {
            throw new IllegalArgumentException("Faltan datos de la referencia");
        }
    }

    /** Una referencia nueva: nace en borrador. */
    public static Reference create(Content content, Instant now) {
        return new Reference(UUID.randomUUID(), content, ReferenceStatus.DRAFT, now);
    }

    /** La misma referencia con otro contenido; conserva identidad, estado y fecha de alta. */
    public Reference edit(Content newContent) {
        return new Reference(id, newContent, status, createdAt);
    }

    public boolean isPublished() {
        return status == ReferenceStatus.PUBLISHED;
    }

    public boolean isFilm() {
        return content.kind() == ReferenceKind.FILM;
    }

    /** Lo que se puede editar de una referencia, ya validado. */
    public record Content(String title, ReferenceKind kind, String description, String imageUrl, Difficulty difficulty,
                          List<Guide> guides) {

        public static final int MAX_TITLE = 160;
        public static final int MAX_DESCRIPTION = 4000;
        public static final int MAX_URL = 500;
        public static final int MAX_GUIDES = 15;

        public Content {
            if (title == null || title.isBlank() || title.strip().length() > MAX_TITLE) {
                throw new InvalidReferenceException("El título es obligatorio y admite hasta " + MAX_TITLE + " caracteres");
            }
            if (kind == null) {
                throw new InvalidReferenceException("El tipo es obligatorio");
            }
            if (difficulty == null) {
                throw new InvalidReferenceException("La dificultad es obligatoria");
            }
            description = description == null || description.isBlank() ? null : description.strip();
            if (description != null && description.length() > MAX_DESCRIPTION) {
                throw new InvalidReferenceException("La descripción admite hasta " + MAX_DESCRIPTION + " caracteres");
            }
            imageUrl = imageUrl == null ? null : imageUrl.strip();
            if (imageUrl == null || imageUrl.length() > MAX_URL || !imageUrl.startsWith("https://")) {
                throw new InvalidReferenceException("La imagen es obligatoria: una URL https de hasta " + MAX_URL + " caracteres");
            }
            guides = guides == null ? List.of() : List.copyOf(guides);
            if (guides.size() > MAX_GUIDES) {
                throw new InvalidReferenceException("Una referencia admite hasta " + MAX_GUIDES + " guías");
            }
            title = title.strip();
        }
    }
}
