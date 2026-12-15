package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.application.LessonItem;
import com.photographynow.lessons.application.LessonSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Una clase en un listado: sin vídeo. */
record LessonItemResponse(UUID id, UUID instructorId, String title, String description, String level,
                          int durationSeconds, String thumbnailUrl, boolean premiumOnly, boolean locked,
                          String status, Instant publishedAt, List<String> topics, ProgressResponse progress,
                          boolean favorite) {

    static LessonItemResponse from(LessonItem item) {
        LessonSummary l = item.lesson();
        return new LessonItemResponse(l.id(), l.instructorId(), l.title(), l.description(), l.level().name(),
                l.durationSeconds(), l.thumbnailUrl(), l.premiumOnly(), item.locked(), l.status().name(),
                l.publishedAt(), l.topics(), ProgressResponse.from(l.progress()), l.favorite());
    }
}
