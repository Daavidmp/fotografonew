package com.photographynow.corrections.application.service;

import com.photographynow.corrections.application.port.in.CancelCorrectionUseCase;
import com.photographynow.corrections.application.port.out.CancelCorrectionPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionNotFoundException;
import com.photographynow.corrections.domain.CorrectionNotOpenException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class CancelCorrectionService implements CancelCorrectionUseCase {

    private final LoadCorrectionPort loadCorrection;
    private final CancelCorrectionPort cancelCorrection;

    CancelCorrectionService(LoadCorrectionPort loadCorrection, CancelCorrectionPort cancelCorrection) {
        this.loadCorrection = loadCorrection;
        this.cancelCorrection = cancelCorrection;
    }

    @Override
    public void cancel(UUID requesterId, CorrectionId id) {
        Correction correction = loadCorrection.findById(id).orElseThrow(() -> new CorrectionNotFoundException(id));

        correction.cancel(requesterId);   // no es suya → no encontrada; ya cogida → no disponible

        // Atómico: si un corrector la coge justo ahora, esto devuelve false y gana el corrector.
        if (!cancelCorrection.cancelIfRequested(id, requesterId)) {
            throw new CorrectionNotOpenException();
        }
    }
}
