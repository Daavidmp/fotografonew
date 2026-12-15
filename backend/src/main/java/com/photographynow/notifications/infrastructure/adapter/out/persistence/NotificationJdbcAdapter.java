package com.photographynow.notifications.infrastructure.adapter.out.persistence;

import com.photographynow.notifications.application.NotificationView;
import com.photographynow.notifications.application.Paging;
import com.photographynow.notifications.application.port.out.NotificationStorePort;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Bandeja en PostgreSQL con SQL explícito. La columna {@code data} es jsonb: se escribe con CAST y se lee como texto. */
@Component
class NotificationJdbcAdapter implements NotificationStorePort {

    private static final String SELECT = """
            SELECT id, user_id, type, title, body, data::text AS data, read_at, created_at
              FROM notifications
             WHERE user_id = :user
            """;
    private static final String ORDER = " ORDER BY created_at DESC, id DESC LIMIT :size OFFSET :offset";

    private final JdbcClient jdbc;
    private final JsonMapper json;

    NotificationJdbcAdapter(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void save(NotificationView n) {
        jdbc.sql("""
                        INSERT INTO notifications (id, user_id, type, title, body, data, created_at)
                        VALUES (:id, :user, :type, :title, :body, CAST(:data AS jsonb), :createdAt)
                        """)
                .param("id", n.id()).param("user", n.userId()).param("type", n.type()).param("title", n.title())
                .param("body", n.body(), Types.VARCHAR)
                .param("data", json.writeValueAsString(n.data()))
                .param("createdAt", utc(n.createdAt()))
                .update();
    }

    @Override
    public List<NotificationView> findByUser(UUID userId, boolean unreadOnly, Paging paging) {
        String sql = SELECT + (unreadOnly ? " AND read_at IS NULL" : "") + ORDER;
        return jdbc.sql(sql).param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query(this::map).list();
    }

    @Override
    public long countUnread(UUID userId) {
        return jdbc.sql("SELECT count(*) FROM notifications WHERE user_id = :user AND read_at IS NULL")
                .param("user", userId).query(Long.class).single();
    }

    @Override
    public boolean markRead(UUID userId, UUID notificationId, Instant at) {
        // Condicional: dos peticiones a la vez no se pisan y la primera fecha de lectura se conserva.
        int updated = jdbc.sql("UPDATE notifications SET read_at = :at WHERE id = :id AND user_id = :user AND read_at IS NULL")
                .param("at", utc(at)).param("id", notificationId).param("user", userId).update();
        if (updated > 0) {
            return true;
        }
        return jdbc.sql("SELECT count(*) FROM notifications WHERE id = :id AND user_id = :user")
                .param("id", notificationId).param("user", userId).query(Long.class).single() > 0;
    }

    @Override
    public void markAllRead(UUID userId, Instant at) {
        jdbc.sql("UPDATE notifications SET read_at = :at WHERE user_id = :user AND read_at IS NULL")
                .param("at", utc(at)).param("user", userId).update();
    }

    @SuppressWarnings("unchecked")
    private NotificationView map(ResultSet rs, int row) throws SQLException {
        Map<String, String> data = json.readValue(rs.getString("data"), Map.class);
        OffsetDateTime readAt = rs.getObject("read_at", OffsetDateTime.class);
        return new NotificationView(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class),
                rs.getString("type"), rs.getString("title"), rs.getString("body"), data,
                readAt == null ? null : readAt.toInstant(), rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }

    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
