package com.photographynow.bookings.infrastructure.adapter.out.persistence;

import com.photographynow.bookings.application.port.out.StaffProfilePort;
import com.photographynow.bookings.domain.StaffProfile;
import java.sql.Types;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Perfiles de profesor en SQL. Los temas se validan contra {@code topics}, que es un catálogo de solo lectura
 * compartido: se consulta con SQL propio, sin depender de otro contexto.
 */
@Component
class StaffProfileJdbcAdapter implements StaffProfilePort {

    private final JdbcClient jdbc;

    StaffProfileJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<StaffProfile> find(UUID userId) {
        return jdbc.sql("SELECT user_id, headline, bio, accepts_corrections, accepts_bookings, session_price_cents, "
                        + "session_minutes FROM staff_profiles WHERE user_id = :id")
                .param("id", userId)
                .query((rs, n) -> new StaffProfile(rs.getObject("user_id", UUID.class), rs.getString("headline"),
                        rs.getString("bio"), rs.getBoolean("accepts_corrections"), rs.getBoolean("accepts_bookings"),
                        rs.getObject("session_price_cents", Integer.class), rs.getInt("session_minutes"), Set.of()))
                .optional()
                .map(profile -> new StaffProfile(profile.userId(), profile.headline(), profile.bio(),
                        profile.acceptsCorrections(), profile.acceptsBookings(), profile.sessionPriceCents(),
                        profile.sessionMinutes(), topicsOf(userId)));
    }

    private Set<String> topicsOf(UUID userId) {
        return new LinkedHashSet<>(jdbc.sql("SELECT topic_code FROM staff_topics WHERE user_id = :id ORDER BY topic_code")
                .param("id", userId).query((rs, n) -> rs.getString(1)).list());
    }

    @Override
    public void save(StaffProfile profile) {
        jdbc.sql("INSERT INTO staff_profiles(user_id, headline, bio, accepts_corrections, accepts_bookings, "
                        + "session_price_cents, session_minutes) "
                        + "VALUES (:id, :headline, :bio, :corrections, :bookings, :price, :minutes) "
                        + "ON CONFLICT (user_id) DO UPDATE SET headline = EXCLUDED.headline, bio = EXCLUDED.bio, "
                        + "accepts_corrections = EXCLUDED.accepts_corrections, accepts_bookings = EXCLUDED.accepts_bookings, "
                        + "session_price_cents = EXCLUDED.session_price_cents, session_minutes = EXCLUDED.session_minutes")
                .param("id", profile.userId()).param("headline", profile.headline())
                .param("bio", profile.bio(), Types.VARCHAR)
                .param("corrections", profile.acceptsCorrections()).param("bookings", profile.acceptsBookings())
                .param("price", profile.sessionPriceCents(), Types.INTEGER)
                .param("minutes", profile.sessionMinutes())
                .update();
        jdbc.sql("DELETE FROM staff_topics WHERE user_id = :id").param("id", profile.userId()).update();
        for (String topic : profile.topics()) {
            jdbc.sql("INSERT INTO staff_topics(user_id, topic_code) VALUES (:id, :topic)")
                    .param("id", profile.userId()).param("topic", topic).update();
        }
    }

    @Override
    public Set<String> unknownTopics(Collection<String> codes) {
        if (codes.isEmpty()) {
            return Set.of();
        }
        List<String> known = jdbc.sql("SELECT code FROM topics WHERE code IN (:codes)")
                .param("codes", List.copyOf(codes)).query((rs, n) -> rs.getString(1)).list();
        Set<String> unknown = new TreeSet<>(codes);
        unknown.removeAll(new HashSet<>(known));
        return unknown;
    }
}
