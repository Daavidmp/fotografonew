package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.port.in.SubmitChallengeUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeLevelPort;
import com.photographynow.challenges.application.port.out.ChallengePhotosPort;
import com.photographynow.challenges.application.port.out.ChallengeRewardsPort;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import com.photographynow.challenges.domain.AlreadySubmittedException;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeLockedException;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.PhotoNotAvailableException;
import com.photographynow.challenges.domain.Submission;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class SubmitChallengeService implements SubmitChallengeUseCase {

    /** Insignia que se concede al resolver un reto con algún consejo del tema luz. */
    static final String NATURAL_LIGHT_BADGE = "NATURAL_LIGHT";

    private final ChallengeCatalogPort catalog;
    private final ChallengeLevelPort levels;
    private final ChallengePhotosPort photos;
    private final SubmissionPort submissions;
    private final ChallengeRewardsPort rewards;
    private final Clock clock;

    SubmitChallengeService(ChallengeCatalogPort catalog, ChallengeLevelPort levels, ChallengePhotosPort photos,
                           SubmissionPort submissions, ChallengeRewardsPort rewards, Clock clock) {
        this.catalog = catalog;
        this.levels = levels;
        this.photos = photos;
        this.submissions = submissions;
        this.rewards = rewards;
        this.clock = clock;
    }

    @Override
    public Submission submit(UUID userId, UUID challengeId, UUID photoId) {
        Challenge challenge = catalog.findById(challengeId).filter(Challenge::isPublished)
                .orElseThrow(ChallengeNotFoundException::new);
        if (challenge.isLockedFor(levels.levelOf(userId))) {
            throw new ChallengeLockedException(challenge.minLevel());
        }
        if (!photos.isActivePhotoOwnedBy(photoId, userId)) {
            throw new PhotoNotAvailableException();   // no se distingue "no existe" de "es de otra persona"
        }

        Submission submission = Submission.submit(challengeId, userId, photoId, clock.instant());
        if (!submissions.insertIfAbsent(submission)) {
            throw new AlreadySubmittedException();
        }

        // Solo llega aquí quien ganó la carrera: el XP y la insignia se piden una única vez por envío.
        int xp = challenge.xpReward() > 0 ? rewards.awardXp(userId, submission.id(), challenge.xpReward()) : 0;
        if (xp > 0) {
            submissions.setXpAwarded(submission.id(), xp);
            submission = submission.withXpAwarded(xp);
        }
        if (challenge.hasLightTip()) {
            rewards.awardBadge(userId, NATURAL_LIGHT_BADGE);
        }
        rewards.recordActivity(userId);
        return submission;
    }
}
