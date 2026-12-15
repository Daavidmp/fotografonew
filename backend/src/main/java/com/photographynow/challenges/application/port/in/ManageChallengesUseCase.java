package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.Actor;
import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.domain.Challenge;
import java.util.List;
import java.util.UUID;

/** Gestión de retos (solo instructor o administrador; si no, {@code StaffOnlyException}). */
public interface ManageChallengesUseCase {

    /** Crea un reto en borrador. */
    Challenge create(Actor actor, Challenge.Content content);

    /** Reemplaza el contenido y todos los consejos. @throws com.photographynow.challenges.domain.ChallengeNotFoundException si no existe */
    Challenge update(Actor actor, UUID challengeId, Challenge.Content content);

    /** Todos los retos, en cualquier estado. */
    List<Challenge> listAll(Actor actor, Paging paging);
}
