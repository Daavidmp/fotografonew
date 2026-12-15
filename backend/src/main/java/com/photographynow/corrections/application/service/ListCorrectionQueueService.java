package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.application.port.in.ListCorrectionQueueUseCase;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.NotAllowedToCorrectException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ListCorrectionQueueService implements ListCorrectionQueueUseCase {

    private final LoadCorrectionPort loadCorrection;

    ListCorrectionQueueService(LoadCorrectionPort loadCorrection) {
        this.loadCorrection = loadCorrection;
    }

    @Override
    public List<Correction> queue(Actor actor, Paging paging) {
        if (!actor.canCorrect()) {
            throw new NotAllowedToCorrectException("Solo los correctores pueden ver la cola de correcciones");
        }
        return loadCorrection.findOpen(actor.userId(), paging);
    }
}
