package com.photographynow.lessons.application;

import com.photographynow.lessons.domain.Level;
import com.photographynow.lessons.domain.LessonStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Una clase tal como sale en los listados: sin vídeo ni capítulos. {@code progress} es null si no la ha empezado. */
public record LessonSummary(UUID id, UUID instructorId, String title, String description, Level level,
                            int durationSeconds, String thumbnailUrl, boolean premiumOnly, LessonStatus status,
                            Instant publishedAt, List<String> topics, LessonProgress progress, boolean favorite) {
}
