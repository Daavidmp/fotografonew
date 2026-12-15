package com.photographynow.corrections.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Petición de corrección de una foto. La alumna la crea, un corrector la coge y la completa con sugerencias.
 * <p>
 * Referencia a la foto y a las personas por su {@code UUID}, no por tipos de otros contextos.
 */
public final class Correction {

    public static final int MAX_MARKS = 3;
    public static final int MAX_NOTE_LENGTH = 500;
    public static final int MAX_SUGGESTIONS = 10;

    private final CorrectionId id;
    private final UUID photoId;
    private final UUID studentId;
    private final Set<Topic> topics;
    private final List<Mark> marks;
    private final String note;
    private final Instant requestedAt;
    private UUID correctorId;
    private CorrectionStatus status;
    private Instant acceptedAt;
    private List<Suggestion> suggestions;
    private Crop crop;
    private Instant completedAt;

    private Correction(CorrectionId id, UUID photoId, UUID studentId, UUID correctorId, CorrectionStatus status,
                       Set<Topic> topics, List<Mark> marks, String note, Instant requestedAt, Instant acceptedAt,
                       List<Suggestion> suggestions, Crop crop, Instant completedAt) {
        this.id = Objects.requireNonNull(id);
        this.photoId = Objects.requireNonNull(photoId);
        this.studentId = Objects.requireNonNull(studentId);
        this.correctorId = correctorId;
        this.status = Objects.requireNonNull(status);
        this.topics = Collections.unmodifiableSet(topics.isEmpty() ? EnumSet.noneOf(Topic.class) : EnumSet.copyOf(topics));
        this.marks = List.copyOf(marks);
        this.note = note;
        this.requestedAt = Objects.requireNonNull(requestedAt);
        this.acceptedAt = acceptedAt;
        this.suggestions = List.copyOf(suggestions);
        this.crop = crop;
        this.completedAt = completedAt;
    }

    public static Correction request(UUID studentId, UUID photoId, Set<Topic> topics, List<Mark> marks,
                                     String note, Instant now) {
        List<Mark> validMarks = marks == null ? List.of() : marks;
        if (validMarks.size() > MAX_MARKS) {
            throw new InvalidCorrectionException("Puedes marcar como máximo " + MAX_MARKS + " puntos");
        }
        return new Correction(CorrectionId.generate(), photoId, studentId, null, CorrectionStatus.REQUESTED,
                topics == null ? Set.of() : topics, validMarks, cleanNote(note), now, null, List.of(), null, null);
    }

    public static Correction restore(CorrectionId id, UUID photoId, UUID studentId, UUID correctorId,
                                     CorrectionStatus status, Set<Topic> topics, List<Mark> marks, String note,
                                     Instant requestedAt, Instant acceptedAt,
                                     List<Suggestion> suggestions, Crop crop, Instant completedAt) {
        return new Correction(id, photoId, studentId, correctorId, status, topics, marks, note,
                requestedAt, acceptedAt, suggestions, crop, completedAt);
    }

    /**
     * Comprueba que {@code correctorId} puede coger esta corrección. Se separa de {@link #accept} porque quien
     * la coge de verdad es una operación atómica en la base de datos (dos correctores a la vez), y esta
     * comprobación va antes para dar el mensaje de error correcto.
     */
    public void ensureCanBeAcceptedBy(UUID correctorId) {
        if (studentId.equals(correctorId)) {
            throw new NotAllowedToCorrectException("No puedes corregir tu propia foto");
        }
        if (status != CorrectionStatus.REQUESTED) {
            throw new CorrectionNotOpenException();
        }
    }

    public void accept(UUID correctorId, Instant now) {
        ensureCanBeAcceptedBy(correctorId);
        this.correctorId = correctorId;
        this.status = CorrectionStatus.IN_PROGRESS;
        this.acceptedAt = Objects.requireNonNull(now);
    }

    /** Solo la propia alumna, y solo mientras ningún corrector la haya cogido. */
    public void cancel(UUID requesterId) {
        if (!studentId.equals(requesterId)) {
            throw new CorrectionNotFoundException(id);
        }
        if (status != CorrectionStatus.REQUESTED) {
            throw new CorrectionNotOpenException();
        }
        this.status = CorrectionStatus.CANCELLED;
    }

    /**
     * El corrector que la lleva la entrega: sugerencias numeradas (al menos una, hasta {@value #MAX_SUGGESTIONS}) y,
     * si quiere, un recorte. Solo se completa una vez.
     */
    public void complete(UUID correctorId, List<Suggestion> suggestions, Crop crop, Instant now) {
        if (status != CorrectionStatus.IN_PROGRESS) {
            throw new CorrectionNotOpenException(status == CorrectionStatus.COMPLETED
                    ? "Esta corrección ya está completada"
                    : "Solo se puede completar una corrección que está en curso");
        }
        if (!correctorId.equals(this.correctorId)) {
            throw new NotAllowedToCorrectException("Esta corrección la lleva otra persona");
        }
        if (suggestions == null || suggestions.isEmpty()) {
            throw new InvalidCorrectionException("Añade al menos una sugerencia");
        }
        if (suggestions.size() > MAX_SUGGESTIONS) {
            throw new InvalidCorrectionException("Puedes dar como máximo " + MAX_SUGGESTIONS + " sugerencias");
        }
        this.suggestions = List.copyOf(suggestions);
        this.crop = crop;
        this.status = CorrectionStatus.COMPLETED;
        this.completedAt = Objects.requireNonNull(now);
    }

    /**
     * Quién puede verla: la alumna autora, el corrector que la tiene asignada y un administrador.
     * Cualquier corrector puede ver las que están sin coger, para decidir si cogerlas.
     */
    public boolean isVisibleTo(UUID userId, boolean isCorrector, boolean isAdmin) {
        if (isAdmin || studentId.equals(userId)) {
            return true;
        }
        return isCorrector && (status == CorrectionStatus.REQUESTED || userId.equals(correctorId));
    }

    private static String cleanNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String clean = note.strip();
        if (clean.length() > MAX_NOTE_LENGTH) {
            throw new InvalidCorrectionException("La nota no puede superar los " + MAX_NOTE_LENGTH + " caracteres");
        }
        return clean;
    }

    public CorrectionId id() { return id; }
    public UUID photoId() { return photoId; }
    public UUID studentId() { return studentId; }
    public UUID correctorId() { return correctorId; }
    public CorrectionStatus status() { return status; }
    public Set<Topic> topics() { return topics; }
    public List<Mark> marks() { return marks; }
    public String note() { return note; }
    public Instant requestedAt() { return requestedAt; }
    public Instant acceptedAt() { return acceptedAt; }
    public List<Suggestion> suggestions() { return suggestions; }
    public Crop crop() { return crop; }
    public Instant completedAt() { return completedAt; }
}
