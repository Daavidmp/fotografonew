package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.port.in.SetDailyChallengeUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.DailyChallengePort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.StaffOnlyException;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class SetDailyChallengeService implements SetDailyChallengeUseCase {

    private final ChallengeCatalogPort catalog;
    private final DailyChallengePort daily;

    SetDailyChallengeService(ChallengeCatalogPort catalog, DailyChallengePort daily) {
        this.catalog = catalog;
        this.daily = daily;
    }

    @Override
    public void set(Actor actor, LocalDate day, UUID challengeId) {
        if (!actor.staff()) {
            throw new StaffOnlyException();
        }
        catalog.findById(challengeId).filter(Challenge::isPublished).orElseThrow(ChallengeNotFoundException::new);
        daily.upsert(day, challengeId);
    }
}
