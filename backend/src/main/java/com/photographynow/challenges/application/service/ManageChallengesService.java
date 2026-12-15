package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.in.ManageChallengesUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeWritePort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.StaffOnlyException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ManageChallengesService implements ManageChallengesUseCase {

    private final ChallengeCatalogPort catalog;
    private final ChallengeWritePort write;
    private final Clock clock;

    ManageChallengesService(ChallengeCatalogPort catalog, ChallengeWritePort write, Clock clock) {
        this.catalog = catalog;
        this.write = write;
        this.clock = clock;
    }

    @Override
    public Challenge create(Actor actor, Challenge.Content content) {
        requireStaff(actor);
        Challenge challenge = Challenge.create(content, clock.instant());
        write.insert(challenge);
        return challenge;
    }

    @Override
    public Challenge update(Actor actor, UUID challengeId, Challenge.Content content) {
        requireStaff(actor);
        Challenge edited = catalog.findById(challengeId).orElseThrow(ChallengeNotFoundException::new)
                .edit(content, clock.instant());
        if (!write.update(edited)) {
            throw new ChallengeNotFoundException();
        }
        return edited;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Challenge> listAll(Actor actor, Paging paging) {
        requireStaff(actor);
        return catalog.findAll(paging);
    }

    private static void requireStaff(Actor actor) {
        if (!actor.staff()) {
            throw new StaffOnlyException();
        }
    }
}
