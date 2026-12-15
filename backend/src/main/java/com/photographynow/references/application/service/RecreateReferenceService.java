package com.photographynow.references.application.service;

import com.photographynow.references.application.AttemptResult;
import com.photographynow.references.application.port.in.RecreateReferenceUseCase;
import com.photographynow.references.application.port.out.AttemptPort;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.application.port.out.ReferencePhotosPort;
import com.photographynow.references.application.port.out.ReferenceRewardsPort;
import com.photographynow.references.domain.Attempt;
import com.photographynow.references.domain.PhotoNotAvailableException;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceNotFoundException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class RecreateReferenceService implements RecreateReferenceUseCase {

    /** Insignia que se concede al recrear una referencia de cine. */
    static final String CINEPHILE_BADGE = "CINEPHILE";

    private final ReferenceCatalogPort catalog;
    private final ReferencePhotosPort photos;
    private final AttemptPort attempts;
    private final ReferenceRewardsPort rewards;
    private final Clock clock;

    RecreateReferenceService(ReferenceCatalogPort catalog, ReferencePhotosPort photos, AttemptPort attempts,
                             ReferenceRewardsPort rewards, Clock clock) {
        this.catalog = catalog;
        this.photos = photos;
        this.attempts = attempts;
        this.rewards = rewards;
        this.clock = clock;
    }

    @Override
    public AttemptResult recreate(UUID userId, UUID referenceId, UUID photoId) {
        Reference reference = catalog.findById(referenceId).filter(Reference::isPublished)
                .orElseThrow(ReferenceNotFoundException::new);
        if (!photos.isActivePhotoOwnedBy(photoId, userId)) {
            throw new PhotoNotAvailableException();   // no se distingue "no existe" de "es de otra persona"
        }

        Attempt attempt = Attempt.of(referenceId, userId, photoId, clock.instant());
        attempts.insert(attempt);

        int xp = rewards.awardXp(userId, attempt.id(), ATTEMPT_XP);
        if (reference.isFilm()) {
            rewards.awardBadge(userId, CINEPHILE_BADGE);
        }
        rewards.recordActivity(userId);
        return new AttemptResult(attempt, xp);
    }
}
