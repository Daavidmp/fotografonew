package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.domain.Correction;
import java.util.List;

/** La cola de correcciones sin coger, de la más antigua a la más reciente. Solo para correctores. */
public interface ListCorrectionQueueUseCase {

    /**
     * No incluye las propias del corrector.
     *
     * @throws com.photographynow.corrections.domain.NotAllowedToCorrectException si no es corrector
     */
    List<Correction> queue(Actor actor, Paging paging);
}
