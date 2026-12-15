package com.photographynow.challenges.application.service;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.port.in.ChangeChallengeStatusUseCase;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeWritePort;
import com.photographynow.challenges.domain.ChallengeNotFoundException;
import com.photographynow.challenges.domain.ChallengeStateException;
import com.photographynow.challenges.domain.ChallengeStatus;
import com.photographynow.challenges.domain.StaffOnlyException;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ChangeChallengeStatusService implements ChangeChallengeStatusUseCase {

    private final ChallengeWritePort write;
    private final ChallengeCatalogPort catalog;

    ChangeChallengeStatusService(ChallengeWritePort write, ChallengeCatalogPort catalog) {
        this.write = write;
        this.catalog = catalog;
    }

    @Override
    public void publish(Actor actor, UUID challengeId) {
        change(actor, challengeId, Set.of(ChallengeStatus.DRAFT), ChallengeStatus.PUBLISHED, "Solo se puede publicar un borrador");
    }

    @Override
    public void archive(Actor actor, UUID challengeId) {
        change(actor, challengeId, Set.of(ChallengeStatus.DRAFT, ChallengeStatus.PUBLISHED), ChallengeStatus.ARCHIVED,
                "El reto ya estaba archivado");
    }

    private void change(Actor actor, UUID id, Set<ChallengeStatus> from, ChallengeStatus to, String conflict) {
        if (!actor.staff()) {
            throw new StaffOnlyException();
        }
        if (!write.transition(id, from, to)) {
            // El UPDATE condicional no cambió nada: o no existe, o estaba en otro estado
            if (catalog.findById(id).isEmpty()) {
                throw new ChallengeNotFoundException();
            }
            throw new ChallengeStateException(conflict);
        }
    }
}
