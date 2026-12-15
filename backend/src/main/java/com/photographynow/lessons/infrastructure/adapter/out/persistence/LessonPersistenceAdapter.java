package com.photographynow.lessons.infrastructure.adapter.out.persistence;

import com.photographynow.lessons.application.port.out.LoadLessonPort;
import com.photographynow.lessons.application.port.out.SaveLessonPort;
import com.photographynow.lessons.domain.Chapter;
import com.photographynow.lessons.domain.Lesson;
import com.photographynow.lessons.domain.LessonContent;
import com.photographynow.lessons.domain.LessonStatus;
import com.photographynow.lessons.domain.Level;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Guarda y lee clases con SQL explícito. Los cambios de estado son UPDATE condicionales (atómicos); la edición
 * empieza por un UPDATE de la fila, que la bloquea hasta el final de la transacción: dos ediciones simultáneas
 * de los capítulos se ordenan en vez de chocar con la restricción de posición única.
 */
@Component("lessonsPersistenceAdapter")
class LessonPersistenceAdapter implements LoadLessonPort, SaveLessonPort {

    private final JdbcClient jdbc;

    LessonPersistenceAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ lectura

    private record Head(UUID id, UUID instructorId, String title, String description, Level level, int duration,
                        String videoUrl, String thumbnailUrl, boolean premiumOnly, LessonStatus status,
                        Instant publishedAt, Instant createdAt, Instant updatedAt) {
    }

    @Override
    public Optional<Lesson> findById(UUID lessonId) {
        Optional<Head> head = jdbc.sql("""
                SELECT id, instructor_id, title, description, level, duration_seconds, video_url, thumbnail_url,
                       premium_only, status, published_at, created_at, updated_at
                  FROM lessons WHERE id = :id
                """).param("id", lessonId).query(LessonPersistenceAdapter::mapHead).optional();
        return head.map(h -> {
            Set<String> topics = new LinkedHashSet<>(jdbc.sql(
                    "SELECT topic_code FROM lesson_topics WHERE lesson_id = :id ORDER BY topic_code")
                    .param("id", lessonId).query(String.class).list());
            List<Chapter> chapters = jdbc.sql(
                    "SELECT position, title, start_seconds FROM lesson_chapters WHERE lesson_id = :id ORDER BY position")
                    .param("id", lessonId)
                    .query((rs, n) -> new Chapter(rs.getInt("position"), rs.getString("title"), rs.getInt("start_seconds")))
                    .list();
            LessonContent content = new LessonContent(h.title(), h.description(), h.level(), h.duration(), h.videoUrl(),
                    h.thumbnailUrl(), h.premiumOnly(), topics, chapters);
            return new Lesson(h.id(), h.instructorId(), content, h.status(), h.publishedAt(), h.createdAt(), h.updatedAt());
        });
    }

    private static Head mapHead(ResultSet rs, int row) throws SQLException {
        return new Head(rs.getObject("id", UUID.class), rs.getObject("instructor_id", UUID.class),
                rs.getString("title"), rs.getString("description"), Level.valueOf(rs.getString("level")),
                rs.getInt("duration_seconds"), rs.getString("video_url"), rs.getString("thumbnail_url"),
                rs.getBoolean("premium_only"), LessonStatus.valueOf(rs.getString("status")),
                instant(rs, "published_at"), instant(rs, "created_at"), instant(rs, "updated_at"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    // ------------------------------------------------------------------ escritura

    @Override
    public void insert(Lesson lesson) {
        LessonContent c = lesson.content();
        jdbc.sql("""
                INSERT INTO lessons (id, instructor_id, title, description, level, duration_seconds, video_url,
                                     thumbnail_url, premium_only, status, published_at, created_at, updated_at)
                VALUES (:id, :instructor, :title, :description, :level, :duration, :video, :thumbnail, :premium,
                        :status, :publishedAt, :createdAt, :updatedAt)
                """)
                .param("id", lesson.id()).param("instructor", lesson.instructorId())
                .param("title", c.title()).param("description", c.description())
                .param("level", c.level().name()).param("duration", c.durationSeconds())
                .param("video", c.videoUrl()).param("thumbnail", c.thumbnailUrl())
                .param("premium", c.premiumOnly()).param("status", lesson.status().name())
                .param("publishedAt", utc(lesson.publishedAt()))
                .param("createdAt", utc(lesson.createdAt())).param("updatedAt", utc(lesson.updatedAt()))
                .update();
        insertTopicsAndChapters(lesson.id(), c);
    }

    @Override
    public boolean update(Lesson lesson) {
        LessonContent c = lesson.content();
        int rows = jdbc.sql("""
                UPDATE lessons SET title = :title, description = :description, level = :level,
                                   duration_seconds = :duration, video_url = :video, thumbnail_url = :thumbnail,
                                   premium_only = :premium
                 WHERE id = :id AND status <> 'ARCHIVED'
                """)
                .param("id", lesson.id()).param("title", c.title()).param("description", c.description())
                .param("level", c.level().name()).param("duration", c.durationSeconds())
                .param("video", c.videoUrl()).param("thumbnail", c.thumbnailUrl()).param("premium", c.premiumOnly())
                .update();
        if (rows == 0) {
            return false;
        }
        jdbc.sql("DELETE FROM lesson_topics WHERE lesson_id = :id").param("id", lesson.id()).update();
        jdbc.sql("DELETE FROM lesson_chapters WHERE lesson_id = :id").param("id", lesson.id()).update();
        insertTopicsAndChapters(lesson.id(), c);
        return true;
    }

    @Override
    public boolean publish(UUID lessonId, Instant at) {
        return jdbc.sql("""
                UPDATE lessons SET status = 'PUBLISHED', published_at = :at
                 WHERE id = :id AND status = 'DRAFT'
                   AND EXISTS (SELECT 1 FROM lesson_topics t WHERE t.lesson_id = lessons.id)
                """).param("id", lessonId).param("at", utc(at)).update() == 1;
    }

    @Override
    public boolean archive(UUID lessonId) {
        return jdbc.sql("UPDATE lessons SET status = 'ARCHIVED' WHERE id = :id AND status <> 'ARCHIVED'")
                .param("id", lessonId).update() == 1;
    }

    private void insertTopicsAndChapters(UUID lessonId, LessonContent c) {
        for (String topic : c.topics()) {
            jdbc.sql("INSERT INTO lesson_topics (lesson_id, topic_code) VALUES (:id, :topic)")
                    .param("id", lessonId).param("topic", topic).update();
        }
        for (Chapter chapter : c.chapters()) {
            jdbc.sql("INSERT INTO lesson_chapters (lesson_id, position, title, start_seconds) VALUES (:id, :position, :title, :start)")
                    .param("id", lessonId).param("position", chapter.position())
                    .param("title", chapter.title()).param("start", chapter.startSeconds()).update();
        }
    }

    static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
