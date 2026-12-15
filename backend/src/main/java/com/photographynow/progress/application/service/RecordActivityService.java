package com.photographynow.progress.application.service;

import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import com.photographynow.progress.application.port.out.ActivityPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.Streak;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El "día" de la racha es el día UTC según el reloj inyectado. */
@Service
@Transactional
class RecordActivityService implements RecordActivityUseCase {

    static final int STREAK_BADGE_DAYS = 7;

    private final ActivityPort activity;
    private final BadgeGranter granter;
    private final Clock clock;

    RecordActivityService(ActivityPort activity, BadgeGranter granter, Clock clock) {
        this.activity = activity;
        this.granter = granter;
        this.clock = clock;
    }

    @Override
    public void recordToday(UUID userId) {
        if (userId == null) {
            return;
        }
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        activity.record(userId, today);
        if (Streak.current(activity.daysUpTo(userId, today), today) >= STREAK_BADGE_DAYS) {
            granter.grant(userId, Badge.STREAK_7);
        }
    }
}
