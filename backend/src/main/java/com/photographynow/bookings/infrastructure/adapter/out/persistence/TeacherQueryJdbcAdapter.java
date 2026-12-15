package com.photographynow.bookings.infrastructure.adapter.out.persistence;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.TeacherRow;
import com.photographynow.bookings.application.port.out.TeacherQueryPort;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.StatementSpec;
import org.springframework.stereotype.Component;

/** Listado de profesores: perfil, próximo hueco libre (subconsulta) y temas (una segunda consulta para toda la página). */
@Component
class TeacherQueryJdbcAdapter implements TeacherQueryPort {

    private static final String BASE = "SELECT p.user_id, p.headline, p.session_price_cents, p.session_minutes, "
            + "(SELECT min(s.starts_at) FROM availability_slots s "
            + "  WHERE s.staff_id = p.user_id AND s.status = 'OPEN' AND s.starts_at > :now) AS next_slot "
            + "FROM staff_profiles p WHERE p.accepts_bookings = true ";
    private static final String BY_TOPIC = "AND EXISTS (SELECT 1 FROM staff_topics t "
            + "WHERE t.user_id = p.user_id AND t.topic_code = :topic) ";
    private static final String ORDER = "ORDER BY next_slot ASC NULLS LAST, p.user_id LIMIT :size OFFSET :offset";

    private record Row(UUID userId, String headline, Integer price, int minutes, Instant nextSlot) {
    }

    private final JdbcClient jdbc;

    TeacherQueryJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TeacherRow> findBookable(String topic, Instant now, Paging paging) {
        StatementSpec statement = jdbc.sql(BASE + (topic == null ? "" : BY_TOPIC) + ORDER)
                .param("now", Sql.ts(now)).param("size", paging.size()).param("offset", paging.offset());
        if (topic != null) {
            statement = statement.param("topic", topic);
        }
        List<Row> rows = statement.query((rs, n) -> new Row(rs.getObject("user_id", UUID.class), rs.getString("headline"),
                rs.getObject("session_price_cents", Integer.class), rs.getInt("session_minutes"),
                Sql.instant(rs, "next_slot"))).list();
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<String>> topics = new HashMap<>();
        jdbc.sql("SELECT user_id, topic_code FROM staff_topics WHERE user_id IN (:ids) ORDER BY topic_code")
                .param("ids", rows.stream().map(Row::userId).toList())
                .query((rs, n) -> Map.entry(rs.getObject("user_id", UUID.class), rs.getString("topic_code")))
                .list()
                .forEach(pair -> topics.computeIfAbsent(pair.getKey(), k -> new ArrayList<>()).add(pair.getValue()));
        return rows.stream()
                .map(r -> new TeacherRow(r.userId(), r.headline(), r.price(), r.minutes(),
                        topics.getOrDefault(r.userId(), List.of()), r.nextSlot()))
                .toList();
    }
}
