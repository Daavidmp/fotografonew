package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.port.in.CompleteCorrectionUseCase;
import com.photographynow.corrections.application.port.out.CompleteCorrectionPort;
import com.photographynow.corrections.application.port.out.CorrectionNotificationsPort;
import com.photographynow.corrections.application.port.out.CorrectionRewardsPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CompleteCorrectionService implements CompleteCorrectionUseCase {

    private final LoadCorrectionPort loadCorrection;
    private final CompleteCorrectionPort completeCorrection;
    private final CorrectionRewardsPort rewards;
    private final CorrectionNotificationsPort notifications;
    private final Clock clock;

    CompleteCorrectionService(LoadCorrectionPort loadCorrection, CompleteCorrectionPort completeCorrection,
                              CorrectionRewardsPort rewards, CorrectionNotificationsPort notifications, Clock clock) {
        this.loadCorrection = loadCorrection;
        this.completeCorrection = completeCorrection;
        this.rewards = rewards;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Correction complete(Actor actor, CorrectionId id, Command command) {
        Correction correction = loadCorrection.findById(id)
                .filter(c -> c.isVisibleTo(actor.userId(), actor.corrector(), actor.admin()))
                .orElseThrow(() -> new CorrectionNotFoundException(id));

        // Reglas de negocio con su mensaje claro (la lleva otro, no está en curso, sin sugerencias...)
        Instant now = clock.instant();
        correction.complete(actor.userId(), command.suggestions(), command.crop(), now);

        // La decisión definitiva es atómica: si se entrega dos veces a la vez, solo una pasa.
        if (!completeCorrection.completeIfInProgress(id, actor.userId(), command.suggestions(), command.crop(), now)) {
            throw new CorrectionNotOpenException("Esta corrección ya está completada");
        }
        // Solo quien gana la carrera llega aquí, así que el premio y el aviso salen una única vez.
        rewards.correctionDelivered(correction.studentId(), id.value());
        notifications.completed(correction.studentId(), id.value());
        return correction;
    }
}
