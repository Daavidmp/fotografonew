package com.photographynow.progress.application.service;

import com.photographynow.progress.application.Paging;
import com.photographynow.progress.application.port.in.ListXpHistoryUseCase;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.XpEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListXpHistoryService implements ListXpHistoryUseCase {

    private final XpLedgerPort ledger;

    ListXpHistoryService(XpLedgerPort ledger) {
        this.ledger = ledger;
    }

    @Override
    public List<XpEntry> list(UUID userId, Paging paging) {
        return ledger.page(userId, paging);
    }
}
