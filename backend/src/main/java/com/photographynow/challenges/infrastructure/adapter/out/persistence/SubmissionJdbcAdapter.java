package com.photographynow.challenges.infrastructure.adapter.out.persistence;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.out.SubmissionPort;
import com.photographynow.challenges.domain.Submission;
import com.photographynow.challenges.domain.SubmissionStatus;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Envíos de retos sobre JdbcClient. */
@Component
class SubmissionJdbcAdapter implements SubmissionPort {

    private final JdbcClient jdbc;

    SubmissionJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * La tabla no tiene índice único por (persona, reto) y no se pueden crear migraciones, así que la exclusión
     * se hace aquí: un cerrojo de aviso de PostgreSQL ligado a la transacción, con clave persona+reto, serializa
     * los envíos simultáneos de la misma pareja. El cerrojo se pide en una sentencia y el INSERT va en otra,
     * porque en READ COMMITTED cada sentencia toma su propia instantánea: la segunda ya ve lo que confirmó
     * quien tenía el cerrojo antes. Los envíos de personas o retos distintos no se bloquean entre sí.
     */
    @Override
    public boolean insertIfAbsent(Submission s) {
        jdbc.sql("SELECT count(*) FROM (SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))) lock_row")
                .param("key", "challenge-submission:" + s.userId() + ":" + s.challengeId())
                .query(Long.class).single();
        return jdbc.sql("INSERT INTO challenge_submissions (id, challenge_id, user_id, photo_id, status, xp_awarded, submitted_at) "
                        + "SELECT :id, :challenge, :user, :photo, :status, :xp, :at "
                        + "WHERE NOT EXISTS (SELECT 1 FROM challenge_submissions WHERE user_id = :user AND challenge_id = :challenge)")
                .param("id", s.id()).param("challenge", s.challengeId()).param("user", s.userId()).param("photo", s.photoId())
                .param("status", s.status().name()).param("xp", s.xpAwarded())
                .param("at", OffsetDateTime.ofInstant(s.submittedAt(), ZoneOffset.UTC))
                .update() == 1;
    }

    @Override
    public void setXpAwarded(UUID submissionId, int xp) {
        jdbc.sql("UPDATE challenge_submissions SET xp_awarded = :xp WHERE id = :id")
                .param("xp", xp).param("id", submissionId).update();
    }

    @Override
    public List<Entry> findByUser(UUID userId, Paging paging) {
        return jdbc.sql("SELECT s.id, s.challenge_id, s.user_id, s.photo_id, s.status, s.xp_awarded, s.submitted_at, c.title "
                        + "FROM challenge_submissions s JOIN challenges c ON c.id = s.challenge_id "
                        + "WHERE s.user_id = :user ORDER BY s.submitted_at DESC, s.id DESC LIMIT :size OFFSET :offset")
                .param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query((rs, n) -> new Entry(new Submission(rs.getObject("id", UUID.class), rs.getObject("challenge_id", UUID.class),
                        rs.getObject("user_id", UUID.class), rs.getObject("photo_id", UUID.class),
                        SubmissionStatus.valueOf(rs.getString("status")), rs.getInt("xp_awarded"),
                        rs.getObject("submitted_at", OffsetDateTime.class).toInstant()), rs.getString("title")))
                .list();
    }

    @Override
    public Set<UUID> submittedChallengeIds(UUID userId, Collection<UUID> challengeIds) {
        if (challengeIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(jdbc.sql("SELECT DISTINCT challenge_id FROM challenge_submissions "
                        + "WHERE user_id = :user AND challenge_id IN (:ids)")
                .param("user", userId).param("ids", challengeIds)
                .query((rs, n) -> rs.getObject("challenge_id", UUID.class)).list());
    }
}
