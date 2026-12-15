package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.application.LessonDetail;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonContent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** El detalle de una clase. {@code videoUrl} es null si está bloqueada (premium sin acceso). */
record LessonDetailResponse(UUID id, UUID instructorId, String title, String description, String level,
                            int durationSeconds, String videoUrl, String thumbnailUrl, boolean premiumOnly,
                            boolean locked, String status, Instant publishedAt, Instant createdAt, Instant updatedAt,
                            List<String> topics, List<ChapterResponse> chapters, ProgressResponse progress,
                            boolean favorite) {

    record ChapterResponse(int position, String title, int startSeconds) {
    }

    static LessonDetailResponse from(LessonDetail detail) {
        Lesson lesson = detail.lesson();
        LessonContent c = lesson.content();
        return new LessonDetailResponse(lesson.id(), lesson.instructorId(), c.title(), c.description(),
                c.level().name(), c.durationSeconds(), detail.locked() ? null : c.videoUrl(), c.thumbnailUrl(),
                c.premiumOnly(), detail.locked(), lesson.status().name(), lesson.publishedAt(), lesson.createdAt(),
                lesson.updatedAt(), List.copyOf(c.topics()),
                c.chapters().stream().map(ch -> new ChapterResponse(ch.position(), ch.title(), ch.startSeconds())).toList(),
                ProgressResponse.from(detail.progress()), detail.favorite());
    }

    /** Para quien gestiona la clase: nunca está bloqueada y no tiene progreso propio que enseñar. */
    static LessonDetailResponse forManager(Lesson lesson) {
        return from(new LessonDetail(lesson, false, null, false));
    }
}
