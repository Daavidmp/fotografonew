package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.domain.Submission;
import java.util.UUID;

/** Resolver un reto con una foto propia. */
public interface SubmitChallengeUseCase {

    /**
     * @throws com.photographynow.challenges.domain.ChallengeNotFoundException si el reto no está publicado
     * @throws com.photographynow.challenges.domain.ChallengeLockedException si falta nivel
     * @throws com.photographynow.challenges.domain.PhotoNotAvailableException si la foto no es de quien envía
     * @throws com.photographynow.challenges.domain.AlreadySubmittedException si ya había enviado este reto
     */
    Submission submit(UUID userId, UUID challengeId, UUID photoId);
}
