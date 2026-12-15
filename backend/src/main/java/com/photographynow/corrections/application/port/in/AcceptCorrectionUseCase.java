package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;

/** Que un corrector coja una corrección de la cola. */
public interface AcceptCorrectionUseCase {

    /**
     * @throws com.photographynow.corrections.domain.NotAllowedToCorrectException si no es corrector o es su propia foto
     * @throws com.photographynow.corrections.domain.CorrectionNotFoundException  si no existe
     * @throws com.photographynow.corrections.domain.CorrectionNotOpenException   si otro corrector se adelantó o la alumna la canceló
     */
    Correction accept(Actor actor, CorrectionId id);
}
