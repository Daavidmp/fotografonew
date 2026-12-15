package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.application.port.in.GetDailyChallengeUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.challenges.application.port.out.DailyChallengePort;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Solo lee: si nadie ha elegido el reto del día, lo deduce del calendario sin escribir nada. */
@Service
@Transactional(readOnly = true)
class GetDailyChallengeService implements GetDailyChallengeUseCase {

    private final DailyChallengePort daily;
    private final ChallengeCatalogPort catalog;
    private final ChallengeLevelPort levels;
    private final SubmissionPort submissions;
    private final Clock clock;

    GetDailyChallengeService(DailyChallengePort daily, ChallengeCatalogPort catalog, ChallengeLevelPort levels,
                             SubmissionPort submissions, Clock clock) {
        this.daily = daily;
        this.catalog = catalog;
        this.levels = levels;
        this.submissions = submissions;
        this.clock = clock;
    }

    @Override
    public ChallengeView today(UUID userId) {
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        int level = levels.levelOf(userId);
        Challenge challenge = daily.findChallengeId(today)
                .flatMap(catalog::findById)
                .filter(Challenge::isPublished)      // si el elegido se archivó después, se cae al cálculo
                .orElseGet(() -> pickFor(today, level));
        boolean sent = !submissions.submittedChallengeIds(userId, List.of(challenge.id())).isEmpty();
        return new ChallengeView(challenge, challenge.isLockedFor(level), sent);
    }

    /** Día del año módulo cantidad, sobre la lista ordenada por id: el mismo resultado todo el día. */
    private Challenge pickFor(LocalDate day, int level) {
        List<Challenge> candidates = catalog.findPublishedUpToLevel(level);
        if (candidates.isEmpty()) {
            throw new ChallengeNotFoundException();
        }
        Challenge chosen = candidates.get(day.getDayOfYear() % candidates.size());
        return catalog.findById(chosen.id()).orElseThrow(ChallengeNotFoundException::new);   // con sus consejos
    }
}
