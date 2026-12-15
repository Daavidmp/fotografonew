package com.photographynow.corrections.infrastructure.adapter.out.persistence;

import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Topic;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

/**
 * Fila de {@code corrections} con sus temas ({@code correction_topics}), marcas ({@code correction_marks})
 * y sugerencias ({@code correction_suggestions}).
 */
@Entity
@Table(name = "corrections")
class CorrectionJpaEntity {

    @Id
    UUID id;

    @Column(name = "photo_id", nullable = false)
    UUID photoId;

    @Column(name = "student_id", nullable = false)
    UUID studentId;

    @Column(name = "corrector_id")
    UUID correctorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    CorrectionStatus status;

    @Column(name = "student_note")
    String studentNote;

    /** Por ahora toda corrección es libre; los retos y referencias usarán otros valores. */
    @Column(nullable = false)
    String origin = "FREE";

    @Column(name = "requested_at", nullable = false, updatable = false)
    Instant requestedAt;

    @Column(name = "accepted_at")
    Instant acceptedAt;

    @Column(name = "completed_at")
    Instant completedAt;

    // Recorte sugerido: las cuatro columnas van juntas o ninguna (lo exige una restricción de la tabla).
    @Column(name = "crop_x", precision = 5, scale = 2)
    BigDecimal cropX;

    @Column(name = "crop_y", precision = 5, scale = 2)
    BigDecimal cropY;

    @Column(name = "crop_width", precision = 5, scale = 2)
    BigDecimal cropWidth;

    @Column(name = "crop_height", precision = 5, scale = 2)
    BigDecimal cropHeight;

    // Cada colección se carga con su propia consulta (FetchMode.SELECT): si no, Hibernate intentaría traer
    // dos listas en un único JOIN y fallaría con MultipleBagFetchException. BatchSize evita una consulta por fila al listar.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "correction_topics", joinColumns = @JoinColumn(name = "correction_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "topic_code", nullable = false)
    @Fetch(FetchMode.SELECT)
    @BatchSize(size = 50)
    Set<Topic> topics = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "correction_marks", joinColumns = @JoinColumn(name = "correction_id"))
    @Fetch(FetchMode.SELECT)
    @BatchSize(size = 50)
    List<MarkJpa> marks = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "correction_suggestions", joinColumns = @JoinColumn(name = "correction_id"))
    @Fetch(FetchMode.SELECT)
    @BatchSize(size = 50)
    List<SuggestionJpa> suggestions = new ArrayList<>();

    protected CorrectionJpaEntity() {
        // lo exige JPA
    }
}
