package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.LessonDetail;
import com.photographynow.lessons.application.port.in.GetLessonUseCase;
import com.photographynow.lessons.application.port.out.LessonFavoritesPort;
import com.photographynow.lessons.application.port.out.LessonProgressPort;
import com.photographynow.lessons.domain.Lesson;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetLessonService implements GetLessonUseCase {

    private final LessonGate gate;
    private final LessonProgressPort progress;
    private final LessonFavoritesPort favorites;

    GetLessonService(LessonGate gate, LessonProgressPort progress, LessonFavoritesPort favorites) {
        this.gate = gate;
        this.progress = progress;
        this.favorites = favorites;
    }

    @Override
    public LessonDetail get(UUID userId, UUID lessonId) {
        Lesson lesson = gate.published(lessonId);
        return new LessonDetail(lesson, gate.isLocked(lesson, userId),
                progress.find(userId, lessonId).orElse(null), favorites.isFavorite(userId, lessonId));
    }
}
