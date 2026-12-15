package com.photographynow.challenges.application.port.out;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectura de retos. Solo {@link #findById} trae los consejos; los listados los dejan vacíos. */
public interface ChallengeCatalogPort {

    /** El reto con sus consejos ordenados, en cualquier estado. */
    Optional<Challenge> findById(UUID id);

    /** Retos PUBLISHED, por nivel mínimo y alta; {@code category} nulo = todas. */
    List<Challenge> findPublished(ChallengeCategory category, Paging paging);

    /** Todos los retos, en cualquier estado, los más recientes primero. */
    List<Challenge> findAll(Paging paging);

    /** Retos PUBLISHED con nivel mínimo menor o igual a {@code level}, en orden estable (por id). */
    List<Challenge> findPublishedUpToLevel(int level);
}
