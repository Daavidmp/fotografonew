package com.photographynow.progress.infrastructure.adapter.out.persistence;

import com.photographynow.progress.application.Paging;
import com.photographynow.progress.application.port.out.ActivityPort;
import com.photographynow.progress.application.port.out.BadgePort;
import com.photographynow.progress.application.port.out.LevelCatalogPort;
import com.photographynow.progress.application.port.out.XpLedgerPort;
import com.photographynow.progress.domain.Badge;
import com.photographynow.progress.domain.EarnedBadge;
import com.photographynow.progress.domain.Level;
import com.photographynow.progress.domain.XpEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * SQL explícito sobre las tablas de progreso. La idempotencia la dan los índices únicos
 * ({@code INSERT ... ON CONFLICT DO NOTHING}): el número de filas afectadas dice si "ganó" esta llamada.
 */
@Component
class ProgressJdbcAdapter implements XpLedgerPort, LevelCatalogPort, BadgePort, ActivityPort {

    private final JdbcClient jdbc;

    ProgressJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ XP

    @Override
    public boolean insert(UUID userId, String sourceType, UUID sourceId, int amount) {
        return jdbc.sql("""
                        INSERT INTO xp_events (user_id, amount, source_type, source_id)
                        VALUES (:user, :amount, :type, :source)
                        ON CONFLICT (user_id, source_type, source_id) DO NOTHING
                        """)
                .param("user", userId).param("amount", amount).param("type", sourceType).param("source", sourceId)
                .update() == 1;
    }

    @Override
    public int totalXp(UUID userId) {
        return jdbc.sql("SELECT COALESCE(SUM(amount), 0)::integer FROM xp_events WHERE user_id = :user")
                .param("user", userId).query(Integer.class).single();
    }

    @Override
    public List<XpEntry> page(UUID userId, Paging paging) {
        return jdbc.sql("""
                        SELECT id, amount, source_type, source_id, created_at
                          FROM xp_events WHERE user_id = :user
                         ORDER BY created_at DESC, id DESC
                         LIMIT :size OFFSET :offset
                        """)
                .param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query((rs, n) -> new XpEntry(rs.getLong("id"), rs.getInt("amount"), rs.getString("source_type"),
                        rs.getObject("source_id", UUID.class), rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .list();
    }

    // ------------------------------------------------------------------ niveles

    @Override
    public List<Level> levels() {
        return jdbc.sql("SELECT number, name, min_xp FROM levels ORDER BY min_xp")
                .query((rs, n) -> new Level(rs.getInt("number"), rs.getString("name"), rs.getInt("min_xp"))).list();
    }

    // ------------------------------------------------------------------ insignias

    @Override
    public Optional<Badge> find(String code) {
        return jdbc.sql("SELECT code, name, description, icon FROM badges WHERE code = :code")
                .param("code", code).query((rs, n) -> badge(rs)).optional();
    }

    @Override
    public List<Badge> all() {
        return jdbc.sql("SELECT code, name, description, icon FROM badges ORDER BY code")
                .query((rs, n) -> badge(rs)).list();
    }

    @Override
    public List<EarnedBadge> earnedBy(UUID userId) {
        return jdbc.sql("""
                        SELECT b.code, b.name, b.description, b.icon, ub.awarded_at
                          FROM user_badges ub JOIN badges b ON b.code = ub.badge_code
                         WHERE ub.user_id = :user
                         ORDER BY ub.awarded_at, b.code
                        """)
                .param("user", userId)
                .query((rs, n) -> new EarnedBadge(badge(rs), rs.getObject("awarded_at", OffsetDateTime.class).toInstant()))
                .list();
    }

    @Override
    public boolean grant(UUID userId, String badgeCode) {
        return jdbc.sql("INSERT INTO user_badges (user_id, badge_code) VALUES (:user, :code) ON CONFLICT DO NOTHING")
                .param("user", userId).param("code", badgeCode).update() == 1;
    }

    private static Badge badge(ResultSet rs) throws SQLException {
        return new Badge(rs.getString("code"), rs.getString("name"), rs.getString("description"), rs.getString("icon"));
    }

    // ------------------------------------------------------------------ actividad

    @Override
    public void record(UUID userId, LocalDate day) {
        jdbc.sql("INSERT INTO activity_days (user_id, day) VALUES (:user, :day) ON CONFLICT DO NOTHING")
                .param("user", userId).param("day", day).update();
    }

    // ponytail: carga todos los días con actividad; si alguien acumulara años de datos, limitar con una ventana.
    @Override
    public List<LocalDate> daysUpTo(UUID userId, LocalDate lastDay) {
        return jdbc.sql("SELECT day FROM activity_days WHERE user_id = :user AND day <= :last ORDER BY day DESC")
                .param("user", userId).param("last", lastDay)
                .query((rs, n) -> rs.getObject("day", LocalDate.class)).list();
    }
}
