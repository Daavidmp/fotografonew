package com.photographynow.lessons.application.service;

import com.photographynow.lessons.application.LessonProgress;
import com.photographynow.lessons.application.port.in.WatchLessonUseCase;
import com.photographynow.lessons.application.port.out.LessonProgressPort;
import com.photographynow.lessons.application.port.out.LessonRewardsPort;
import com.photographynow.lessons.domain.InvalidLessonException;
import com.photographynow.lessons.domain.Lesson;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class WatchLessonService implements WatchLessonUseCase {

    private final LessonGate gate;
    private final LessonProgressPort progress;
    private final LessonRewardsPort rewards;
    private final Clock clock;

    WatchLessonService(LessonGate gate, LessonProgressPort progress, LessonRewardsPort rewards, Clock clock) {
        this.gate = gate;
        this.progress = progress;
        this.rewards = rewards;
        this.clock = clock;
    }

    @Override
    public LessonProgress saveProgress(UUID userId, UUID lessonId, int positionSeconds) {
        if (positionSeconds < 0) {
            throw new InvalidLessonException("La posición no puede ser negativa");
        }
        Lesson lesson = gate.unlocked(lessonId, userId);
        int position = Math.min(positionSeconds, lesson.content().durationSeconds());
        LessonProgress saved = progress.savePosition(userId, lessonId, position, clock.instant());
        rewards.activityToday(userId);
        return saved;
    }

    @Override
    public LessonProgress complete(UUID userId, UUID lessonId) {
        Lesson lesson = gate.unlocked(lessonId, userId);
        boolean firstTime = progress.markCompleted(userId, lessonId, lesson.content().durationSeconds(), clock.instant());
        if (firstTime) {
            rewards.lessonCompleted(userId, lessonId, Lesson.COMPLETION_XP);
        }
        rewards.activityToday(userId);
        return progress.find(userId, lessonId).orElseThrow();
    }
}
