package com.photographynow.lessons.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LessonTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final String VIDEO = "https://cdn.example.com/v/1.m3u8";

    private static LessonContent content(Set<String> topics, List<Chapter> chapters) {
        return new LessonContent("  Regla de tercios ", "desc", Level.BEGINNER, 600, VIDEO, null, false, topics, chapters);
    }

    @Test
    void content_is_normalized() {
        LessonContent c = new LessonContent(" Luz ", "  ", Level.ADVANCED, 60, " " + VIDEO + " ", "", true,
                Set.of(" light ", "Color"), null);

        assertThat(c.title()).isEqualTo("Luz");
        assertThat(c.description()).isNull();
        assertThat(c.videoUrl()).isEqualTo(VIDEO);
        assertThat(c.thumbnailUrl()).isNull();
        assertThat(c.topics()).containsExactlyInAnyOrder("LIGHT", "COLOR");
        assertThat(c.chapters()).isEmpty();
    }

    @Test
    void invalid_content_is_rejected() {
        assertThatThrownBy(() -> new LessonContent(" ", null, Level.BEGINNER, 60, VIDEO, null, false, Set.of(), List.of()))
                .isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> new LessonContent("t", null, null, 60, VIDEO, null, false, Set.of(), List.of()))
                .isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> new LessonContent("t", null, Level.BEGINNER, 0, VIDEO, null, false, Set.of(), List.of()))
                .isInstanceOf(InvalidLessonException.class);
        for (String bad : new String[] {null, "", "http://cdn.example.com/v", "ftp://x.com/v", "https://", "no es url",
                "https://cdn.example.com/" + "a".repeat(2100)}) {
            assertThatThrownBy(() -> new LessonContent("t", null, Level.BEGINNER, 60, bad, null, false, Set.of(), List.of()))
                    .as("video %s", bad).isInstanceOf(InvalidLessonException.class);
        }
        assertThatThrownBy(() -> new LessonContent("t", null, Level.BEGINNER, 60, VIDEO, "http://x.com/t.png", false, Set.of(), List.of()))
                .isInstanceOf(InvalidLessonException.class);
    }

    @Test
    void chapters_must_be_consecutive_increasing_and_inside_the_video() {
        assertThat(content(Set.of(), List.of(new Chapter(1, "a", 0), new Chapter(2, "b", 100))).chapters()).hasSize(2);

        assertThatThrownBy(() -> content(Set.of(), List.of(new Chapter(2, "a", 0)))).isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> content(Set.of(), List.of(new Chapter(1, "a", 0), new Chapter(3, "b", 10))))
                .isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> content(Set.of(), List.of(new Chapter(1, "a", 50), new Chapter(2, "b", 50))))
                .isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> content(Set.of(), List.of(new Chapter(1, "a", 0), new Chapter(2, "b", 600))))
                .isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> new Chapter(1, " ", 0)).isInstanceOf(InvalidLessonException.class);
        assertThatThrownBy(() -> new Chapter(1, "a", -1)).isInstanceOf(InvalidLessonException.class);
    }

    @Test
    void a_new_lesson_is_a_draft_without_publication_date() {
        Lesson lesson = Lesson.draft(UUID.randomUUID(), content(Set.of("LIGHT"), List.of()), NOW);

        assertThat(lesson.status()).isEqualTo(LessonStatus.DRAFT);
        assertThat(lesson.publishedAt()).isNull();
        assertThat(lesson.isPublished()).isFalse();
    }

    @Test
    void publishing_needs_at_least_one_topic() {
        UUID author = UUID.randomUUID();

        assertThatThrownBy(() -> Lesson.draft(author, content(Set.of(), List.of()), NOW).ensurePublishable())
                .isInstanceOf(InvalidLessonException.class);
        Lesson.draft(author, content(Set.of("LIGHT"), List.of()), NOW).ensurePublishable();
    }

    @Test
    void only_the_author_or_an_admin_manages_a_lesson() {
        UUID author = UUID.randomUUID();
        Lesson lesson = Lesson.draft(author, content(Set.of("LIGHT"), List.of()), NOW);

        assertThat(lesson.isManageableBy(author, false)).isTrue();
        assertThat(lesson.isManageableBy(UUID.randomUUID(), true)).isTrue();
        assertThat(lesson.isManageableBy(UUID.randomUUID(), false)).isFalse();
    }

    @Test
    void archived_lessons_cannot_be_edited_nor_published_and_published_ones_keep_their_topics() {
        Lesson draft = Lesson.draft(UUID.randomUUID(), content(Set.of("LIGHT"), List.of()), NOW);
        Lesson archived = new Lesson(draft.id(), draft.instructorId(), draft.content(), LessonStatus.ARCHIVED, null, NOW, NOW);
        Lesson published = new Lesson(draft.id(), draft.instructorId(), draft.content(), LessonStatus.PUBLISHED, NOW, NOW, NOW);

        assertThatThrownBy(() -> archived.edited(content(Set.of("LIGHT"), List.of()), NOW))
                .isInstanceOf(LessonNotEditableException.class);
        assertThatThrownBy(archived::ensurePublishable).isInstanceOf(LessonNotEditableException.class);
        assertThatThrownBy(() -> published.edited(content(Set.of(), List.of()), NOW)).isInstanceOf(InvalidLessonException.class);
        assertThat(published.edited(content(Set.of("COLOR"), List.of()), NOW.plusSeconds(5)).updatedAt()).isEqualTo(NOW.plusSeconds(5));
    }
}
