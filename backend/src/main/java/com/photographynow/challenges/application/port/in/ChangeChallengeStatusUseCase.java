package com.photographynow.challenges.application.port.in;

import com.photographynow.challenges.application.Actor;
import java.util.UUID;

/** Publicar y archivar retos (solo instructor o administrador). */
public interface ChangeChallengeStatusUseCase {

    /** Pasa de borrador a publicado. @throws com.photographynow.challenges.domain.ChallengeStateException si no era borrador */
    void publish(Actor actor, UUID challengeId);

    /** Archiva un reto borrador o publicado. @throws com.photographynow.challenges.domain.ChallengeStateException si ya estaba archivado */
    void archive(Actor actor, UUID challengeId);
}
