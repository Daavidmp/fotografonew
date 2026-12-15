package com.photographynow.references.infrastructure.adapter.out.persistence;

import com.photographynow.references.application.Paging;
import com.photographynow.references.application.port.out.ReferenceCatalogPort;
import com.photographynow.references.application.port.out.ReferenceWritePort;
import com.photographynow.references.domain.Difficulty;
import com.photographynow.references.domain.Guide;
import com.photographynow.references.domain.GuideAspect;
import com.photographynow.references.domain.Reference;
import com.photographynow.references.domain.ReferenceKind;
import com.photographynow.references.domain.ReferenceStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Referencias y guías sobre JdbcClient. Se escribe en SQL porque las consultas son directas y los cambios de
 * estado tienen que ser un único UPDATE condicional.
 */
@Component
class ReferenceJdbcAdapter implements ReferenceCatalogPort, ReferenceWritePort {

    private static final String COLUMNS = "r.id, r.title, r.kind, r.description, r.image_url, r.difficulty, r.status, r.created_at";
    private static final String FROM = " FROM visual_references r";

    private final JdbcClient jdbc;

    ReferenceJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------ lectura

    @Override
    public Optional<Reference> findById(UUID id) {
        Optional<Reference> row = jdbc.sql("SELECT " + COLUMNS + FROM + " WHERE r.id = :id")
                .param("id", id).query(ReferenceJdbcAdapter::mapRow).optional();
        return row.map(reference -> withGuides(reference, loadGuides(id)));
    }

    @Override
    public List<Reference> findPublished(ReferenceKind kind, Difficulty difficulty, Paging paging) {
        String filters = (kind == null ? "" : " AND r.kind = :kind") + (difficulty == null ? "" : " AND r.difficulty = :difficulty");
        JdbcClient.StatementSpec spec = jdbc.sql("SELECT " + COLUMNS + FROM + " WHERE r.status = 'PUBLISHED'" + filters
                + " ORDER BY r.created_at DESC, r.id LIMIT :size OFFSET :offset");
        if (kind != null) {
            spec = spec.param("kind", kind.name());
        }
        if (difficulty != null) {
            spec = spec.param("difficulty", difficulty.name());
        }
        return spec.param("size", paging.size()).param("offset", paging.offset()).query(ReferenceJdbcAdapter::mapRow).list();
    }

    @Override
    public List<Reference> findAll(Paging paging) {
        return jdbc.sql("SELECT " + COLUMNS + FROM + " ORDER BY r.created_at DESC, r.id LIMIT :size OFFSET :offset")
                .param("size", paging.size()).param("offset", paging.offset()).query(ReferenceJdbcAdapter::mapRow).list();
    }

    @Override
    public List<Reference> findFavorites(UUID userId, Paging paging) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM reference_favorites f JOIN visual_references r ON r.id = f.reference_id "
                        + "WHERE f.user_id = :user AND r.status = 'PUBLISHED' ORDER BY f.created_at DESC, r.id LIMIT :size OFFSET :offset")
                .param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query(ReferenceJdbcAdapter::mapRow).list();
    }

    private List<Guide> loadGuides(UUID referenceId) {
        return jdbc.sql("SELECT aspect, body FROM reference_guides WHERE reference_id = :id ORDER BY position")
                .param("id", referenceId)
                .query((rs, n) -> new Guide(GuideAspect.valueOf(rs.getString("aspect")), rs.getString("body"))).list();
    }

    private static Reference withGuides(Reference reference, List<Guide> guides) {
        Reference.Content c = reference.content();
        return new Reference(reference.id(), new Reference.Content(c.title(), c.kind(), c.description(), c.imageUrl(),
                c.difficulty(), guides), reference.status(), reference.createdAt());
    }

    private static Reference mapRow(ResultSet rs, int rowNum) throws SQLException {
        Reference.Content content = new Reference.Content(rs.getString("title"), ReferenceKind.valueOf(rs.getString("kind")),
                rs.getString("description"), rs.getString("image_url"), Difficulty.valueOf(rs.getString("difficulty")), List.of());
        return new Reference(rs.getObject("id", UUID.class), content, ReferenceStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }

    // ------------------------------------------------------------------ escritura

    @Override
    public void insert(Reference reference) {
        Reference.Content c = reference.content();
        jdbc.sql("INSERT INTO visual_references (id, title, kind, description, image_url, difficulty, status, created_at) "
                        + "VALUES (:id, :title, :kind, CAST(:description AS text), :image, :difficulty, :status, :createdAt)")
                .param("id", reference.id()).param("title", c.title()).param("kind", c.kind().name())
                .param("description", c.description()).param("image", c.imageUrl()).param("difficulty", c.difficulty().name())
                .param("status", reference.status().name())
                .param("createdAt", OffsetDateTime.ofInstant(reference.createdAt(), ZoneOffset.UTC)).update();
        insertGuides(reference.id(), c.guides());
    }

    @Override
    public boolean update(Reference reference) {
        Reference.Content c = reference.content();
        int rows = jdbc.sql("UPDATE visual_references SET title = :title, kind = :kind, description = CAST(:description AS text), "
                        + "image_url = :image, difficulty = :difficulty WHERE id = :id")
                .param("id", reference.id()).param("title", c.title()).param("kind", c.kind().name())
                .param("description", c.description()).param("image", c.imageUrl()).param("difficulty", c.difficulty().name())
                .update();
        if (rows == 0) {
            return false;
        }
        jdbc.sql("DELETE FROM reference_guides WHERE reference_id = :id").param("id", reference.id()).update();
        insertGuides(reference.id(), c.guides());
        return true;
    }

    private void insertGuides(UUID referenceId, List<Guide> guides) {
        int position = 1;
        for (Guide guide : guides) {
            jdbc.sql("INSERT INTO reference_guides (reference_id, aspect, body, position) VALUES (:reference, :aspect, :body, :position)")
                    .param("reference", referenceId).param("aspect", guide.aspect().name()).param("body", guide.body())
                    .param("position", position++).update();
        }
    }

    @Override
    public boolean transition(UUID id, Set<ReferenceStatus> allowedFrom, ReferenceStatus to) {
        return jdbc.sql("UPDATE visual_references SET status = :to WHERE id = :id AND status IN (:from)")
                .param("to", to.name()).param("id", id)
                .param("from", allowedFrom.stream().map(ReferenceStatus::name).toList())
                .update() > 0;
    }
}
