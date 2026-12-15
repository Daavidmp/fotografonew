package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.port.in.FavoriteLessonUseCase;
import com.photographynow.lessons.application.port.out.LessonFavoritesPort;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class FavoriteLessonService implements FavoriteLessonUseCase {

    private final LessonGate gate;
    private final LessonFavoritesPort favorites;
    private final Clock clock;

    FavoriteLessonService(LessonGate gate, LessonFavoritesPort favorites, Clock clock) {
        this.gate = gate;
        this.favorites = favorites;
        this.clock = clock;
    }

    @Override
    public void add(UUID userId, UUID lessonId) {
        gate.published(lessonId);
        favorites.add(userId, lessonId, clock.instant());
    }

    @Override
    public void remove(UUID userId, UUID lessonId) {
        favorites.remove(userId, lessonId);
    }
}
