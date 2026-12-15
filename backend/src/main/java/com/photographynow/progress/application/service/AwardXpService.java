package com.photographynow.progress.application.service;

import com.photographynow.progress.application.port.in.AwardXpUseCase;
import com.photographynow.progress.application.port.in.RecordActivityUseCase;
import com.photographynow.progress.application.port.out.LevelCatalogPort;
import com.photographynow.progress.application.port.out.ProgressNotifierPort;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.Level;
import com.photographynow.progress.domain.LevelTable;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AwardXpService implements AwardXpUseCase {

    private static final int BADGE_LEVEL = 5;

    private final XpLedgerPort ledger;
    private final LevelCatalogPort levelCatalog;
    private final ProgressNotifierPort notifier;
    private final BadgeGranter granter;
    private final RecordActivityUseCase recordActivity;

    AwardXpService(XpLedgerPort ledger, LevelCatalogPort levelCatalog, ProgressNotifierPort notifier,
                   BadgeGranter granter, RecordActivityUseCase recordActivity) {
        this.ledger = ledger;
        this.levelCatalog = levelCatalog;
        this.notifier = notifier;
        this.granter = granter;
        this.recordActivity = recordActivity;
    }

    @Override
    public AwardResult award(UUID userId, Source source, UUID sourceId, int amount) {
        if (userId == null) {
            return new AwardResult(false, 0, 1);
        }
        LevelTable table = new LevelTable(levelCatalog.levels());
        boolean valid = amount > 0 && source != null && sourceId != null;
        // La inserción es atómica (ON CONFLICT DO NOTHING): con hilos simultáneos solo uno la consigue.
        boolean inserted = valid && ledger.insert(userId, source.name(), sourceId, amount);
        int total = ledger.totalXp(userId);
        Level level = table.levelFor(total);
        if (!inserted) {
            return new AwardResult(false, total, level.number());
        }
        Level before = table.levelFor(total - amount);
        if (level.number() > before.number()) {
            notifier.levelUp(userId, level);
        }
        if (level.number() >= BADGE_LEVEL) {
            granter.grant(userId, Badge.LEVEL_5);
        }
        recordActivity.recordToday(userId);
        return new AwardResult(true, total, level.number());
    }
}
