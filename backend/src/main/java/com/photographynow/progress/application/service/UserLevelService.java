package com.photographynow.progress.application.service;

import com.photographynow.progress.application.port.in.UserLevelUseCase;
import com.photographynow.progress.application.port.out.LevelCatalogPort;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.LevelTable;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class UserLevelService implements UserLevelUseCase {

    private final XpLedgerPort ledger;
    private final LevelCatalogPort levelCatalog;

    UserLevelService(XpLedgerPort ledger, LevelCatalogPort levelCatalog) {
        this.ledger = ledger;
        this.levelCatalog = levelCatalog;
    }

    @Override
    public int levelOf(UUID userId) {
        if (userId == null) {
            return 1;
        }
        return new LevelTable(levelCatalog.levels()).levelFor(ledger.totalXp(userId)).number();
    }
}
