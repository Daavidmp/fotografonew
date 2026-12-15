package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.port.in.AcceptCorrectionUseCase;
import com.photographynow.corrections.application.port.out.AssignCorrectorPort;
import com.photographynow.corrections.application.port.out.CorrectionChatPort;
import com.photographynow.corrections.application.port.out.CorrectionNotificationsPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AcceptCorrectionService implements AcceptCorrectionUseCase {

    private final LoadCorrectionPort loadCorrection;
    private final AssignCorrectorPort assignCorrector;
    private final CorrectionChatPort chat;
    private final CorrectionNotificationsPort notifications;
    private final Clock clock;

    AcceptCorrectionService(LoadCorrectionPort loadCorrection, AssignCorrectorPort assignCorrector,
                            CorrectionChatPort chat, CorrectionNotificationsPort notifications, Clock clock) {
        this.loadCorrection = loadCorrection;
        this.assignCorrector = assignCorrector;
        this.chat = chat;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Correction accept(Actor actor, CorrectionId id) {
        if (!actor.canCorrect()) {
            throw new NotAllowedToCorrectException("Solo los correctores pueden coger correcciones");
        }
        Correction correction = loadCorrection.findById(id).orElseThrow(() -> new CorrectionNotFoundException(id));

        // Reglas de negocio con su mensaje claro (propia foto, ya cogida...)
        correction.ensureCanBeAcceptedBy(actor.userId());

        // La decisión definitiva la toma la base de datos: si otro corrector se adelanta entre medias, aquí falla.
        Instant now = clock.instant();
        if (!assignCorrector.assignIfRequested(id, actor.userId(), now)) {
            throw new CorrectionNotOpenException();
        }
        correction.accept(actor.userId(), now);

        // Misma transacción: o se acepta y se abre el chat, o ninguna de las dos cosas.
        chat.openConversation(id.value(), correction.studentId(), actor.userId());
        notifications.accepted(correction.studentId(), id.value());
        return correction;
    }
}
