package com.photographynow.challenges.application.port.out;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.domain.Submission;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Envíos de retos. */
public interface SubmissionPort {

    /**
     * Guarda el envío solo si esa persona no tenía ya uno para ese reto; es seguro con envíos simultáneos
     * (el repositorio serializa por persona y reto). {@code false} = ya existía.
     */
    boolean insertIfAbsent(Submission submission);

    void setXpAwarded(UUID submissionId, int xp);

    /** Los envíos de la persona, los más recientes primero, con el título del reto. */
    List<Entry> findByUser(UUID userId, Paging paging);

    /** De entre {@code challengeIds}, los que esa persona ya ha enviado. */
    Set<UUID> submittedChallengeIds(UUID userId, Collection<UUID> challengeIds);

    record Entry(Submission submission, String challengeTitle) {
    }
}
