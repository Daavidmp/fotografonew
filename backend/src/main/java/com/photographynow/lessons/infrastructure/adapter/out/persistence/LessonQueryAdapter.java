package com.photographynow.lessons.infrastructure.adapter.out.persistence;

import com.photographynow.lessons.application.CatalogFilter;
import com.photographynow.lessons.application.LessonProgress;
import com.photographynow.lessons.application.LessonSummary;
import com.photographynow.lessons.application.Paging;
import com.photographynow.lessons.application.port.out.LessonCatalogPort;
import com.photographynow.lessons.application.port.out.TopicCatalogPort;
import com.photographynow.lessons.domain.LessonStatus;
import com.photographynow.lessons.domain.Level;
import com.photographynow.lessons.domain.Topic;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Listados de clases: una consulta para la página (con el progreso y el favorito de la persona, por LEFT JOIN)
 * y otra, con {@code IN}, para los temas de todas las filas. Los filtros se añaden al SQL solo si vienen.
 */
@Component("lessonsQueryAdapter")
class LessonQueryAdapter implements LessonCatalogPort, TopicCatalogPort {

    private static final String SELECT = """
            SELECT l.id, l.instructor_id, l.title, l.description, l.level, l.duration_seconds, l.thumbnail_url,
                   l.premium_only, l.status, l.published_at,
                   p.position_seconds, p.completed_at, (f.user_id IS NOT NULL) AS favorite
              FROM lessons l
              LEFT JOIN lesson_progress p ON p.lesson_id = l.id AND p.user_id = :me
              LEFT JOIN lesson_favorites f ON f.lesson_id = l.id AND f.user_id = :me
             WHERE\s""";

    private final JdbcClient jdbc;

    LessonQueryAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<LessonSummary> search(UUID userId, CatalogFilter filter, Paging paging) {
        StringBuilder where = new StringBuilder("l.status = 'PUBLISHED'");
        Map<String, Object> params = new HashMap<>();
        if (filter.level() != null) {
            where.append(" AND l.level = :level");
            params.put("level", filter.level().name());
        }
        if (filter.topic() != null) {
            where.append(" AND EXISTS (SELECT 1 FROM lesson_topics t WHERE t.lesson_id = l.id AND t.topic_code = :topic)");
            params.put("topic", filter.topic());
        }
        if (filter.text() != null) {
            where.append(" AND (l.title ILIKE :text OR l.description ILIKE :text)");
            params.put("text", "%" + escapeLike(filter.text()) + "%");
        }
        return fetch(userId, where.toString(), "l.published_at DESC, l.id DESC", params, paging.size(), paging.offset());
    }

    @Override
    public List<LessonSummary> favorites(UUID userId, Paging paging) {
        return fetch(userId, "l.status = 'PUBLISHED' AND f.user_id IS NOT NULL", "f.created_at DESC, l.id DESC",
                Map.of(), paging.size(), paging.offset());
    }

    @Override
    public List<LessonSummary> completed(UUID userId, Paging paging) {
        return fetch(userId, "l.status = 'PUBLISHED' AND p.completed_at IS NOT NULL", "p.completed_at DESC, l.id DESC",
                Map.of(), paging.size(), paging.offset());
    }

    @Override
    public List<LessonSummary> inProgress(UUID userId, int limit) {
        return fetch(userId, "l.status = 'PUBLISHED' AND p.position_seconds > 0 AND p.completed_at IS NULL",
                "p.last_watched_at DESC, l.id DESC", Map.of(), limit, 0);
    }

    @Override
    public List<LessonSummary> byInstructor(UUID instructorId, Paging paging) {
        return fetch(instructorId, "l.instructor_id = :me", "l.created_at DESC, l.id DESC",
                Map.of(), paging.size(), paging.offset());
    }

    @Override
    public List<Topic> findAll() {
        return jdbc.sql("SELECT code, name, sort_order FROM topics ORDER BY sort_order, code")
                .query((rs, n) -> new Topic(rs.getString("code"), rs.getString("name"), rs.getInt("sort_order")))
                .list();
    }

    private List<LessonSummary> fetch(UUID me, String where, String order, Map<String, Object> extra, int limit, int offset) {
        Map<String, Object> params = new HashMap<>(extra);
        params.put("me", me);
        params.put("limit", limit);
        params.put("offset", offset);
        List<Row> rows = jdbc.sql(SELECT + where + " ORDER BY " + order + " LIMIT :limit OFFSET :offset")
                .params(params).query(LessonQueryAdapter::mapRow).list();
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<String>> topics = new HashMap<>();
        jdbc.sql("SELECT lesson_id, topic_code FROM lesson_topics WHERE lesson_id IN (:ids) ORDER BY topic_code")
                .param("ids", rows.stream().map(Row::id).toList())
                .query((rs, n) -> Map.entry(rs.getObject("lesson_id", UUID.class), rs.getString("topic_code")))
                .list().forEach(e -> topics.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(e.getValue()));
        return rows.stream().map(r -> new LessonSummary(r.id(), r.instructorId(), r.title(), r.description(), r.level(),
                r.duration(), r.thumbnailUrl(), r.premiumOnly(), r.status(),
                r.publishedAt() == null ? null : r.publishedAt().toInstant(),
                topics.getOrDefault(r.id(), List.of()), r.progress(), r.favorite())).toList();
    }

    private record Row(UUID id, UUID instructorId, String title, String description, Level level, int duration,
                       String thumbnailUrl, boolean premiumOnly, LessonStatus status, OffsetDateTime publishedAt,
                       LessonProgress progress, boolean favorite) {
    }

    private static Row mapRow(ResultSet rs, int n) throws SQLException {
        Integer position = rs.getObject("position_seconds", Integer.class);
        LessonProgress progress = position == null ? null
                : new LessonProgress(position, rs.getObject("completed_at") != null);
        return new Row(rs.getObject("id", UUID.class), rs.getObject("instructor_id", UUID.class),
                rs.getString("title"), rs.getString("description"), Level.valueOf(rs.getString("level")),
                rs.getInt("duration_seconds"), rs.getString("thumbnail_url"), rs.getBoolean("premium_only"),
                LessonStatus.valueOf(rs.getString("status")), rs.getObject("published_at", OffsetDateTime.class),
                progress, rs.getBoolean("favorite"));
    }

    /** Para que un % o un _ escritos por la persona se busquen tal cual, no como comodines. */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
