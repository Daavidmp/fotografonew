package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.Actor;
import java.time.LocalDate;
import java.util.UUID;

/** Elegir a mano el reto de un día (solo instructor o administrador). */
public interface SetDailyChallengeUseCase {

    /** Fija o cambia el reto del día. Solo admite retos publicados; si no, {@code ChallengeNotFoundException}. */
    void set(Actor actor, LocalDate day, UUID challengeId);
}
