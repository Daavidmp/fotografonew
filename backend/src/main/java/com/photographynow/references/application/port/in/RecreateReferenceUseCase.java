package com.photographynow.references.application.port.in;

import com.photographynow.references.application.AttemptResult;
import java.util.UUID;

/** Intentar recrear una referencia con una foto propia. */
public interface RecreateReferenceUseCase {

    /** XP fijo que concede cada intento. */
    int ATTEMPT_XP = 50;

    /**
     * @throws com.photographynow.references.domain.ReferenceNotFoundException si la referencia no está publicada
     * @throws com.photographynow.references.domain.PhotoNotAvailableException si la foto no es de quien envía
     */
    AttemptResult recreate(UUID userId, UUID referenceId, UUID photoId);
}
