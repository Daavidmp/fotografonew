package com.photographynow.progress.application.service;

import com.photographynow.progress.application.port.in.AwardBadgeUseCase;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AwardBadgeService implements AwardBadgeUseCase {

    private final BadgeGranter granter;

    AwardBadgeService(BadgeGranter granter) {
        this.granter = granter;
    }

    @Override
    public boolean award(UUID userId, String badgeCode) {
        return granter.grant(userId, badgeCode);
    }
}
