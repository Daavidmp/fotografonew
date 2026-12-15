package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.domain.CorrectionId;
import java.util.UUID;

/** Que la alumna retire su petición mientras ningún corrector la haya cogido. */
public interface CancelCorrectionUseCase {

    /**
     * @throws com.photographynow.corrections.domain.CorrectionNotFoundException si no existe o no es suya
     * @throws com.photographynow.corrections.domain.CorrectionNotOpenException  si un corrector ya la cogió
     */
    void cancel(UUID requesterId, CorrectionId id);
}
