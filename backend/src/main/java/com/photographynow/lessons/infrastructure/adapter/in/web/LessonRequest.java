package com.photographynow.lessons.infrastructure.adapter.in.web;

import com.photographynow.lessons.domain.Chapter;
import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.LessonContent;
import com.photographynow.lessons.domain.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Cuerpo de crear y editar una clase. Los capítulos van completos y en orden (la posición es el lugar en la lista).
 * Toda la validación vive en {@link LessonContent}.
 */
record LessonRequest(String title, String description, Level level, Integer durationSeconds, String videoUrl,
                     String thumbnailUrl, Boolean premiumOnly, Set<String> topics, List<ChapterRequest> chapters) {

    record ChapterRequest(String title, Integer startSeconds) {
    }

    LessonContent toContent() {
        List<Chapter> list = new ArrayList<>();
        if (chapters != null) {
            for (ChapterRequest c : chapters) {
                if (c == null || c.startSeconds() == null) {
                    throw new InvalidLessonException("Cada capítulo necesita título e inicio en segundos");
                }
                list.add(new Chapter(list.size() + 1, c.title(), c.startSeconds()));
            }
        }
        return new LessonContent(title, description, level, durationSeconds == null ? 0 : durationSeconds, videoUrl,
                thumbnailUrl, Boolean.TRUE.equals(premiumOnly), topics, list);
    }
}
