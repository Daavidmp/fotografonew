package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.ChallengeView;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.in.BrowseChallengesUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BrowseChallengesService implements BrowseChallengesUseCase {

    private final ChallengeCatalogPort catalog;
    private final ChallengeLevelPort levels;
    private final SubmissionPort submissions;

    BrowseChallengesService(ChallengeCatalogPort catalog, ChallengeLevelPort levels, SubmissionPort submissions) {
        this.catalog = catalog;
        this.levels = levels;
        this.submissions = submissions;
    }

    @Override
    public List<ChallengeView> list(UUID userId, ChallengeCategory category, Paging paging) {
        List<Challenge> page = catalog.findPublished(category, paging);
        if (page.isEmpty()) {
            return List.of();
        }
        int level = levels.levelOf(userId);
        Set<UUID> sent = submissions.submittedChallengeIds(userId, page.stream().map(Challenge::id).toList());
        return page.stream().map(c -> new ChallengeView(c, c.isLockedFor(level), sent.contains(c.id()))).toList();
    }

    @Override
    public ChallengeView get(UUID userId, UUID challengeId) {
        Challenge challenge = catalog.findById(challengeId).filter(Challenge::isPublished)
                .orElseThrow(ChallengeNotFoundException::new);
        boolean sent = !submissions.submittedChallengeIds(userId, List.of(challengeId)).isEmpty();
        return new ChallengeView(challenge, challenge.isLockedFor(levels.levelOf(userId)), sent);
    }
}
