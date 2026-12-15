package com.photographynow.references.infrastructure.adapter.out.persistence;

import com.photographynow.references.application.port.out.FavoritePort;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Favoritos sobre JdbcClient: la clave primaria (persona, referencia) hace que añadir dos veces sea inofensivo. */
@Component
class FavoriteJdbcAdapter implements FavoritePort {

    private final JdbcClient jdbc;

    FavoriteJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(UUID userId, UUID referenceId) {
        jdbc.sql("INSERT INTO reference_favorites (user_id, reference_id) VALUES (:user, :reference) ON CONFLICT DO NOTHING")
                .param("user", userId).param("reference", referenceId).update();
    }

    @Override
    public void remove(UUID userId, UUID referenceId) {
        jdbc.sql("DELETE FROM reference_favorites WHERE user_id = :user AND reference_id = :reference")
                .param("user", userId).param("reference", referenceId).update();
    }

    @Override
    public Set<UUID> favoriteIds(UUID userId, Collection<UUID> referenceIds) {
        if (referenceIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(jdbc.sql("SELECT reference_id FROM reference_favorites WHERE user_id = :user AND reference_id IN (:ids)")
                .param("user", userId).param("ids", referenceIds)
                .query((rs, n) -> rs.getObject("reference_id", UUID.class)).list());
    }
}
