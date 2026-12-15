package com.photographynow.references.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReferenceDomainTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private static Reference.Content content(ReferenceKind kind, String image) {
        return new Reference.Content("Blade Runner", kind, "Neón y lluvia", image, Difficulty.ADVANCED,
                List.of(new Guide(GuideAspect.LIGHT, "Neones")));
    }

    @Test
    void a_new_reference_is_a_draft_and_only_films_are_films() {
        Reference film = Reference.create(content(ReferenceKind.FILM, "https://img.test/a.jpg"), NOW);

        assertThat(film.status()).isEqualTo(ReferenceStatus.DRAFT);
        assertThat(film.isPublished()).isFalse();
        assertThat(film.isFilm()).isTrue();
        assertThat(Reference.create(content(ReferenceKind.PAINTING, "https://img.test/a.jpg"), NOW).isFilm()).isFalse();
    }

    @Test
    void invalid_content_is_rejected() {
        assertThatThrownBy(() -> content(ReferenceKind.FILM, "http://inseguro.test/a.jpg")).isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> content(ReferenceKind.FILM, null)).isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> content(ReferenceKind.FILM, "https://x.test/" + "a".repeat(500))).isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> new Reference.Content(" ", ReferenceKind.FILM, null, "https://x.test/a.jpg", Difficulty.BEGINNER, null))
                .isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> new Reference.Content("t", null, null, "https://x.test/a.jpg", Difficulty.BEGINNER, null))
                .isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> new Reference.Content("t", ReferenceKind.FILM, null, "https://x.test/a.jpg", null, null))
                .isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> new Guide(null, "texto")).isInstanceOf(InvalidReferenceException.class);
        assertThatThrownBy(() -> new Guide(GuideAspect.LENS, "  ")).isInstanceOf(InvalidReferenceException.class);
    }

    @Test
    void editing_keeps_identity_status_and_creation_date() {
        Reference original = Reference.create(content(ReferenceKind.FILM, "https://img.test/a.jpg"), NOW);
        Reference edited = original.edit(content(ReferenceKind.PAINTING, "https://img.test/b.jpg"));

        assertThat(edited.id()).isEqualTo(original.id());
        assertThat(edited.createdAt()).isEqualTo(NOW);
        assertThat(edited.content().kind()).isEqualTo(ReferenceKind.PAINTING);
    }
}
