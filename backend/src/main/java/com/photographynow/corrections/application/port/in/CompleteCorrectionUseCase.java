package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.Suggestion;
import java.util.List;

/** Que el corrector entregue su trabajo: sugerencias sobre la foto y, opcionalmente, un recorte. */
public interface CompleteCorrectionUseCase {

    /**
     * @throws com.photographynow.corrections.domain.CorrectionNotFoundException  si no existe o no puede verla
     * @throws com.photographynow.corrections.domain.NotAllowedToCorrectException si la lleva otra persona
     * @throws com.photographynow.corrections.domain.CorrectionNotOpenException   si no está en curso (sin coger, cancelada o ya completada)
     * @throws com.photographynow.corrections.domain.InvalidCorrectionException   si no hay sugerencias o hay demasiadas
     */
    Correction complete(Actor actor, CorrectionId id, Command command);

    /** {@code crop} es opcional. */
    record Command(List<Suggestion> suggestions, Crop crop) {
    }
}
