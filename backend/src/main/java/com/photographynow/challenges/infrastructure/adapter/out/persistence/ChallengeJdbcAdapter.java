package com.photographynow.challenges.infrastructure.adapter.out.persistence;

import com.photographynow.challenges.application.Paging;
import com.photographynow.challenges.application.port.out.ChallengeCatalogPort;
import com.photographynow.challenges.application.port.out.ChallengeWritePort;
import com.photographynow.challenges.application.port.out.DailyChallengePort;
import com.photographynow.challenges.domain.Challenge;
import com.photographynow.challenges.domain.ChallengeCategory;
import com.photographynow.challenges.domain.ChallengeStatus;
import com.photographynow.challenges.domain.InvalidChallengeException;
import com.photographynow.challenges.domain.Tip;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Retos, consejos y reto del día sobre JdbcClient. Se escribe en SQL porque las consultas son directas y los
 * cambios de estado tienen que ser un único UPDATE condicional.
 */
@Component
class ChallengeJdbcAdapter implements ChallengeCatalogPort, ChallengeWritePort, DailyChallengePort {

    private static final String COLUMNS = "id, title, description, category, min_level, xp_reward, estimated_minutes, "
            + "thumbnail_url, lesson_id, status, created_at, updated_at";

    private final JdbcClient jdbc;

    ChallengeJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ lectura

    @Override
    public Optional<Challenge> findById(UUID id) {
        Optional<Challenge> row = jdbc.sql("SELECT " + COLUMNS + " FROM challenges WHERE id = :id")
                .param("id", id).query(ChallengeJdbcAdapter::mapRow).optional();
        return row.map(challenge -> withTips(challenge, loadTips(id)));
    }

    @Override
    public List<Challenge> findPublished(ChallengeCategory category, Paging paging) {
        String filter = category == null ? "" : " AND category = :category";
        JdbcClient.StatementSpec spec = jdbc.sql("SELECT " + COLUMNS + " FROM challenges WHERE status = 'PUBLISHED'" + filter
                + " ORDER BY min_level, created_at, id LIMIT :size OFFSET :offset");
        if (category != null) {
            spec = spec.param("category", category.name());
        }
        return spec.param("size", paging.size()).param("offset", paging.offset())
                .query(ChallengeJdbcAdapter::mapRow).list();
    }

    @Override
    public List<Challenge> findAll(Paging paging) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM challenges ORDER BY created_at DESC, id DESC LIMIT :size OFFSET :offset")
                .param("size", paging.size()).param("offset", paging.offset())
                .query(ChallengeJdbcAdapter::mapRow).list();
    }

    @Override
    public List<Challenge> findPublishedUpToLevel(int level) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM challenges WHERE status = 'PUBLISHED' AND min_level <= :level ORDER BY id")
                .param("level", level).query(ChallengeJdbcAdapter::mapRow).list();
    }

    private List<Tip> loadTips(UUID challengeId) {
        return jdbc.sql("SELECT topic_code, title, body FROM challenge_tips WHERE challenge_id = :id ORDER BY position")
                .param("id", challengeId)
                .query((rs, n) -> new Tip(rs.getString("topic_code"), rs.getString("title"), rs.getString("body"))).list();
    }

    private static Challenge withTips(Challenge challenge, List<Tip> tips) {
        Challenge.Content c = challenge.content();
        Challenge.Content content = new Challenge.Content(c.title(), c.description(), c.category(), c.minLevel(), c.xpReward(),
                c.estimatedMinutes(), c.thumbnailUrl(), c.lessonId(), tips);
        return new Challenge(challenge.id(), content, challenge.status(), challenge.createdAt(), challenge.updatedAt());
    }

    private static Challenge mapRow(ResultSet rs, int rowNum) throws SQLException {
        Challenge.Content content = new Challenge.Content(rs.getString("title"), rs.getString("description"),
                ChallengeCategory.valueOf(rs.getString("category")), rs.getInt("min_level"), rs.getInt("xp_reward"),
                rs.getObject("estimated_minutes", Integer.class), rs.getString("thumbnail_url"),
                rs.getObject("lesson_id", UUID.class), List.of());
        return new Challenge(rs.getObject("id", UUID.class), content, ChallengeStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }

    // ------------------------------------------------------------------ escritura

    @Override
    public void insert(Challenge challenge) {
        Challenge.Content c = challenge.content();
        try {
            jdbc.sql("INSERT INTO challenges (id, title, description, category, min_level, xp_reward, estimated_minutes, "
                            + "thumbnail_url, lesson_id, status, created_at, updated_at) "
                            + "VALUES (:id, :title, :description, :category, :minLevel, :xp, CAST(:minutes AS smallint), "
                            + "CAST(:thumbnail AS text), CAST(:lesson AS uuid), :status, :createdAt, :updatedAt)")
                    .param("id", challenge.id()).param("title", c.title()).param("description", c.description())
                    .param("category", c.category().name()).param("minLevel", c.minLevel()).param("xp", c.xpReward())
                    .param("minutes", c.estimatedMinutes()).param("thumbnail", c.thumbnailUrl()).param("lesson", c.lessonId())
                    .param("status", challenge.status().name())
                    .param("createdAt", OffsetDateTime.ofInstant(challenge.createdAt(), ZoneOffset.UTC))
                    .param("updatedAt", OffsetDateTime.ofInstant(challenge.updatedAt(), ZoneOffset.UTC))
                    .update();
            insertTips(challenge.id(), c.tips());
        } catch (DataIntegrityViolationException e) {
            throw unknownReference(e);
        }
    }

    @Override
    public boolean update(Challenge challenge) {
        Challenge.Content c = challenge.content();
        try {
            int rows = jdbc.sql("UPDATE challenges SET title = :title, description = :description, category = :category, "
                            + "min_level = :minLevel, xp_reward = :xp, estimated_minutes = CAST(:minutes AS smallint), "
                            + "thumbnail_url = CAST(:thumbnail AS text), lesson_id = CAST(:lesson AS uuid), updated_at = :updatedAt "
                            + "WHERE id = :id")
                    .param("id", challenge.id()).param("title", c.title()).param("description", c.description())
                    .param("category", c.category().name()).param("minLevel", c.minLevel()).param("xp", c.xpReward())
                    .param("minutes", c.estimatedMinutes()).param("thumbnail", c.thumbnailUrl()).param("lesson", c.lessonId())
                    .param("updatedAt", OffsetDateTime.ofInstant(challenge.updatedAt(), ZoneOffset.UTC))
                    .update();
            if (rows == 0) {
                return false;
            }
            jdbc.sql("DELETE FROM challenge_tips WHERE challenge_id = :id").param("id", challenge.id()).update();
            insertTips(challenge.id(), c.tips());
            return true;
        } catch (DataIntegrityViolationException e) {
            throw unknownReference(e);
        }
    }

    private void insertTips(UUID challengeId, List<Tip> tips) {
        int position = 1;
        for (Tip tip : tips) {
            jdbc.sql("INSERT INTO challenge_tips (challenge_id, topic_code, title, body, position) "
                            + "VALUES (:challenge, CAST(:topic AS varchar), :title, :body, :position)")
                    .param("challenge", challengeId).param("topic", tip.topicCode()).param("title", tip.title())
                    .param("body", tip.body()).param("position", position++).update();
        }
    }

    /** La clase asociada o el tema de un consejo no existen (claves ajenas). */
    private static InvalidChallengeException unknownReference(DataIntegrityViolationException e) {
        return new InvalidChallengeException("La clase asociada o el tema de algún consejo no existen");
    }

    @Override
    public boolean transition(UUID id, Set<ChallengeStatus> allowedFrom, ChallengeStatus to) {
        return jdbc.sql("UPDATE challenges SET status = :to WHERE id = :id AND status IN (:from)")
                .param("to", to.name()).param("id", id)
                .param("from", allowedFrom.stream().map(ChallengeStatus::name).toList())
                .update() > 0;
    }

    // ------------------------------------------------------------------ reto del día

    @Override
    public Optional<UUID> findChallengeId(LocalDate day) {
        return jdbc.sql("SELECT challenge_id FROM daily_challenges WHERE day = :day").param("day", day)
                .query((rs, n) -> rs.getObject("challenge_id", UUID.class)).optional();
    }

    @Override
    public void upsert(LocalDate day, UUID challengeId) {
        jdbc.sql("INSERT INTO daily_challenges (day, challenge_id) VALUES (:day, :challenge) "
                        + "ON CONFLICT (day) DO UPDATE SET challenge_id = EXCLUDED.challenge_id")
                .param("day", day).param("challenge", challengeId).update();
    }
}
