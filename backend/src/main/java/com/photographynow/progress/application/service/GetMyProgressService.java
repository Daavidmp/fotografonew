package com.photographynow.progress.application.service;

import com.photographynow.progress.application.MyProgress;
import com.photographynow.progress.application.port.in.GetMyProgressUseCase;
import com.photographynow.progress.application.port.out.ActivityPort;
import com.photographynow.progress.application.port.out.BadgePort;
import com.photographynow.progress.application.port.out.LevelCatalogPort;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import com.photographynow.progress.domain.Level;
import com.photographynow.progress.domain.LevelTable;
import com.photographynow.progress.domain.Streak;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class GetMyProgressService implements GetMyProgressUseCase {

    private final XpLedgerPort ledger;
    private final LevelCatalogPort levelCatalog;
    private final BadgePort badges;
    private final ActivityPort activity;
    private final Clock clock;

    GetMyProgressService(XpLedgerPort ledger, LevelCatalogPort levelCatalog, BadgePort badges,
                         ActivityPort activity, Clock clock) {
        this.ledger = ledger;
        this.levelCatalog = levelCatalog;
        this.badges = badges;
        this.activity = activity;
        this.clock = clock;
    }

    @Override
    public MyProgress get(UUID userId) {
        LevelTable table = new LevelTable(levelCatalog.levels());
        int total = ledger.totalXp(userId);
        Level level = table.levelFor(total);
        Level next = table.nextAfter(level).orElse(null);
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        int streak = Streak.current(activity.daysUpTo(userId, today), today);
        List<EarnedBadge> earned = badges.earnedBy(userId);
        Set<String> earnedCodes = earned.stream().map(e -> e.badge().code()).collect(Collectors.toSet());
        List<Badge> available = badges.all().stream().filter(b -> !earnedCodes.contains(b.code())).toList();
        return new MyProgress(total, level, next, next == null ? null : next.minXp() - total, streak, earned, available);
    }
}
