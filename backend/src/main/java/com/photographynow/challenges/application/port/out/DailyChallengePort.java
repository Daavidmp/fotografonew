package com.photographynow.challenges.application.port.out;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** El reto elegido a mano para un día concreto. */
public interface DailyChallengePort {

    Optional<UUID> findChallengeId(LocalDate day);

    /** Fija (o cambia) el reto de ese día. */
    void upsert(LocalDate day, UUID challengeId);
}
