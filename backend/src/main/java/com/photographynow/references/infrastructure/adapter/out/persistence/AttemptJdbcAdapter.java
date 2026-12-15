package com.photographynow.references.infrastructure.adapter.out.persistence;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.out.AttemptPort;
import com.photographynow.references.domain.Attempt;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Intentos sobre JdbcClient. */
@Component
class AttemptJdbcAdapter implements AttemptPort {

    private final JdbcClient jdbc;

    AttemptJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insert(Attempt attempt) {
        jdbc.sql("INSERT INTO reference_attempts (id, reference_id, user_id, photo_id, created_at) "
                        + "VALUES (:id, :reference, :user, :photo, :at)")
                .param("id", attempt.id()).param("reference", attempt.referenceId()).param("user", attempt.userId())
                .param("photo", attempt.photoId()).param("at", OffsetDateTime.ofInstant(attempt.createdAt(), ZoneOffset.UTC))
                .update();
    }

    @Override
    public List<Entry> findByUser(UUID userId, Paging paging) {
        return jdbc.sql("SELECT a.id, a.reference_id, a.user_id, a.photo_id, a.created_at, r.title "
                        + "FROM reference_attempts a JOIN visual_references r ON r.id = a.reference_id "
                        + "WHERE a.user_id = :user ORDER BY a.created_at DESC, a.id DESC LIMIT :size OFFSET :offset")
                .param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query((rs, n) -> new Entry(new Attempt(rs.getObject("id", UUID.class), rs.getObject("reference_id", UUID.class),
                        rs.getObject("user_id", UUID.class), rs.getObject("photo_id", UUID.class),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant()), rs.getString("title")))
                .list();
    }
}
