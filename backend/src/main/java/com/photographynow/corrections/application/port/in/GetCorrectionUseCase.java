package com.photographynow.corrections.application.port.in;

import com.photographynow.corrections.application.Actor;
import com.photographynow.corrections.application.CorrectionView;
import com.photographynow.corrections.domain.CorrectionId;

/** Ver una corrección con el enlace a su foto. */
public interface GetCorrectionUseCase {

    /** @throws com.photographynow.corrections.domain.CorrectionNotFoundException si no existe o no puede verla */
    CorrectionView get(Actor actor, CorrectionId id);
}
