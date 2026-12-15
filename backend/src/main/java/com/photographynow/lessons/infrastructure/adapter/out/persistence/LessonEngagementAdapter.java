package com.photographynow.lessons.infrastructure.adapter.out.persistence;

import static com.photographynow.lessons.infrastructure.adapter.out.persistence.LessonPersistenceAdapter.utc;

import com.photographynow.lessons.application.LessonProgress;
import com.photographynow.lessons.application.port.out.LessonFavoritesPort;
import com.photographynow.lessons.application.port.out.LessonProgressPort;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Progreso y favoritas de cada persona. Todo con INSERT ... ON CONFLICT: sin leer antes, así que es seguro en paralelo. */
@Component("lessonsEngagementAdapter")
class LessonEngagementAdapter implements LessonProgressPort, LessonFavoritesPort {

    private final JdbcClient jdbc;

    LessonEngagementAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public LessonProgress savePosition(UUID userId, UUID lessonId, int positionSeconds, Instant now) {
        return jdbc.sql("""
                INSERT INTO lesson_progress (user_id, lesson_id, position_seconds, last_watched_at)
                VALUES (:user, :lesson, :position, :now)
                ON CONFLICT (user_id, lesson_id)
                DO UPDATE SET position_seconds = EXCLUDED.position_seconds, last_watched_at = EXCLUDED.last_watched_at
                RETURNING position_seconds, completed_at
                """)
                .param("user", userId).param("lesson", lessonId).param("position", positionSeconds).param("now", utc(now))
                .query((rs, n) -> new LessonProgress(rs.getInt("position_seconds"), rs.getObject("completed_at") != null))
                .single();
    }

    @Override
    public boolean markCompleted(UUID userId, UUID lessonId, int positionIfNew, Instant now) {
        int inserted = jdbc.sql("""
                INSERT INTO lesson_progress (user_id, lesson_id, position_seconds, completed_at, last_watched_at)
                VALUES (:user, :lesson, :position, :now, :now)
                ON CONFLICT (user_id, lesson_id) DO NOTHING
                """)
                .param("user", userId).param("lesson", lessonId).param("position", positionIfNew).param("now", utc(now))
                .update();
        if (inserted == 1) {
            return true;
        }
        // Ya había fila: solo es "la primera vez" si todavía no tenía fecha de completada.
        return jdbc.sql("""
                UPDATE lesson_progress SET completed_at = :now, last_watched_at = :now
                 WHERE user_id = :user AND lesson_id = :lesson AND completed_at IS NULL
                """)
                .param("user", userId).param("lesson", lessonId).param("now", utc(now))
                .update() == 1;
    }

    @Override
    public Optional<LessonProgress> find(UUID userId, UUID lessonId) {
        return jdbc.sql("SELECT position_seconds, completed_at FROM lesson_progress WHERE user_id = :user AND lesson_id = :lesson")
                .param("user", userId).param("lesson", lessonId)
                .query((rs, n) -> new LessonProgress(rs.getInt("position_seconds"), rs.getObject("completed_at") != null))
                .optional();
    }

    @Override
    public void add(UUID userId, UUID lessonId, Instant now) {
        jdbc.sql("INSERT INTO lesson_favorites (user_id, lesson_id, created_at) VALUES (:user, :lesson, :now) ON CONFLICT DO NOTHING")
                .param("user", userId).param("lesson", lessonId).param("now", utc(now)).update();
    }

    @Override
    public void remove(UUID userId, UUID lessonId) {
        jdbc.sql("DELETE FROM lesson_favorites WHERE user_id = :user AND lesson_id = :lesson")
                .param("user", userId).param("lesson", lessonId).update();
    }

    @Override
    public boolean isFavorite(UUID userId, UUID lessonId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM lesson_favorites WHERE user_id = :user AND lesson_id = :lesson)")
                .param("user", userId).param("lesson", lessonId).query(Boolean.class).single();
    }
}
