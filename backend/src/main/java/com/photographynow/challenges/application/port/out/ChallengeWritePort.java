package com.photographynow.challenges.application.port.out;

import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeStatus;
import java.util.Set;
import java.util.UUID;

/** Escritura de retos. */
public interface ChallengeWritePort {

    void insert(Challenge challenge);

    /** Reemplaza el contenido y los consejos (no toca el estado). {@code false} si el reto no existe. */
    boolean update(Challenge challenge);

    /**
     * Cambio de estado atómico: solo si el reto está ahora en alguno de {@code allowedFrom}. {@code false} si no
     * existe o estaba en otro estado (el caso de uso decide cuál de las dos cosas era).
     */
    boolean transition(UUID id, Set<ChallengeStatus> allowedFrom, ChallengeStatus to);
}
