package com.photographynow.corrections.infrastructure.adapter.out.persistence;

import com.photographynow.corrections.application.Paging;
import com.photographynow.corrections.application.port.out.AssignCorrectorPort;
import com.photographynow.corrections.application.port.out.CancelCorrectionPort;
import com.photographynow.corrections.application.port.out.CompleteCorrectionPort;
import com.photographynow.corrections.application.port.out.LoadCorrectionPort;
import com.photographynow.corrections.application.port.out.SaveCorrectionPort;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionId;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.Suggestion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** Implementa los puertos de correcciones con JPA sobre PostgreSQL. */
@Component
class CorrectionPersistenceAdapter
        implements LoadCorrectionPort, SaveCorrectionPort, AssignCorrectorPort, CancelCorrectionPort, CompleteCorrectionPort {

    private final CorrectionJpaRepository repository;

    CorrectionPersistenceAdapter(CorrectionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Correction> findById(CorrectionId id) {
        return repository.findById(id.value()).map(CorrectionPersistenceAdapter::toDomain);
    }

    @Override
    public List<Correction> findByStudent(UUID studentId, Paging paging) {
        return repository.findByStudentIdOrderByRequestedAtDesc(studentId, PageRequest.of(paging.page(), paging.size()))
                .stream().map(CorrectionPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Correction> findOpen(UUID excludingStudent, Paging paging) {
        return repository.findByStatusExcludingStudent(CorrectionStatus.REQUESTED, excludingStudent,
                        PageRequest.of(paging.page(), paging.size()))
                .stream().map(CorrectionPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Correction save(Correction correction) {
        return toDomain(repository.saveAndFlush(toEntity(correction)));
    }

    @Override
    public boolean assignIfRequested(CorrectionId id, UUID correctorId, Instant at) {
        return repository.assign(id.value(), correctorId, at, CorrectionStatus.REQUESTED, CorrectionStatus.IN_PROGRESS) == 1;
    }

    @Override
    public boolean cancelIfRequested(CorrectionId id, UUID studentId) {
        return repository.cancel(id.value(), studentId, CorrectionStatus.REQUESTED, CorrectionStatus.CANCELLED) == 1;
    }

    @Override
    public boolean completeIfInProgress(CorrectionId id, UUID correctorId, List<Suggestion> suggestions, Crop crop, Instant at) {
        int updated = repository.complete(id.value(), correctorId, at,
                crop == null ? null : percent(crop.x()), crop == null ? null : percent(crop.y()),
                crop == null ? null : percent(crop.width()), crop == null ? null : percent(crop.height()),
                CorrectionStatus.IN_PROGRESS, CorrectionStatus.COMPLETED);
        if (updated != 1) {
            return false;
        }
        // Solo quien ganó la carrera llega aquí, dentro de la misma transacción: se añaden las sugerencias.
        CorrectionJpaEntity entity = repository.findById(id.value()).orElseThrow();
        entity.suggestions = toSuggestionRows(suggestions);
        repository.saveAndFlush(entity);
        return true;
    }

    private static Correction toDomain(CorrectionJpaEntity e) {
        List<Mark> marks = e.marks.stream()
                .sorted(Comparator.comparingInt(m -> m.number))
                .map(m -> new Mark(m.xPercent.doubleValue(), m.yPercent.doubleValue()))
                .toList();
        List<Suggestion> suggestions = e.suggestions.stream()
                .sorted(Comparator.comparingInt(s -> s.position))
                .map(s -> new Suggestion(s.title, s.detail,
                        s.xPercent == null ? null : new Mark(s.xPercent.doubleValue(), s.yPercent.doubleValue())))
                .toList();
        Crop crop = e.cropX == null ? null
                : new Crop(e.cropX.doubleValue(), e.cropY.doubleValue(), e.cropWidth.doubleValue(), e.cropHeight.doubleValue());
        return Correction.restore(new CorrectionId(e.id), e.photoId, e.studentId, e.correctorId, e.status,
                new HashSet<>(e.topics), marks, e.studentNote, e.requestedAt, e.acceptedAt, suggestions, crop, e.completedAt);
    }

    private static CorrectionJpaEntity toEntity(Correction c) {
        CorrectionJpaEntity e = new CorrectionJpaEntity();
        e.id = c.id().value();
        e.photoId = c.photoId();
        e.studentId = c.studentId();
        e.correctorId = c.correctorId();
        e.status = c.status();
        e.studentNote = c.note();
        e.requestedAt = c.requestedAt();
        e.acceptedAt = c.acceptedAt();
        e.completedAt = c.completedAt();
        e.topics = new HashSet<>(c.topics());
        List<MarkJpa> marks = new ArrayList<>();
        IntStream.range(0, c.marks().size()).forEach(i -> {
            Mark m = c.marks().get(i);
            marks.add(new MarkJpa((short) (i + 1), percent(m.x()), percent(m.y())));
        });
        e.marks = marks;
        e.suggestions = toSuggestionRows(c.suggestions());
        if (c.crop() != null) {
            e.cropX = percent(c.crop().x());
            e.cropY = percent(c.crop().y());
            e.cropWidth = percent(c.crop().width());
            e.cropHeight = percent(c.crop().height());
        }
        return e;
    }

    private static List<SuggestionJpa> toSuggestionRows(List<Suggestion> suggestions) {
        List<SuggestionJpa> rows = new ArrayList<>();
        IntStream.range(0, suggestions.size()).forEach(i -> {
            Suggestion s = suggestions.get(i);
            Mark at = s.location();
            rows.add(new SuggestionJpa((short) (i + 1), s.title(), s.detail(),
                    at == null ? null : percent(at.x()), at == null ? null : percent(at.y())));
        });
        return rows;
    }

    private static BigDecimal percent(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
