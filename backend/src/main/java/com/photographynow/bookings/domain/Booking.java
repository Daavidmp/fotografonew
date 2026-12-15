package com.photographynow.bookings.domain;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Reserva de una videollamada: la alumna, el hueco (con su profesor y su horario) y lo que costó en el momento de reservar.
 * Ciclo de vida: PENDING_PAYMENT → CONFIRMED → COMPLETED | NO_SHOW; y CANCELLED desde PENDING_PAYMENT o CONFIRMED.
 * Las reglas de tiempo (ventana de pago, aviso de cancelación) viven aquí y reciben la hora, nunca la leen.
 */
public record Booking(UUID id, UUID slotId, UUID studentId, UUID staffId, BookingStatus status, int priceCents,
                      String currency, String meetingUrl, String note, Instant createdAt, Instant cancelledAt,
                      Instant startsAt, Instant endsAt) {

    /** Una reserva sin pagar libera su hueco pasado este tiempo. */
    public static final Duration PAYMENT_WINDOW = Duration.ofMinutes(15);
    /** La alumna puede cancelar una reserva pagada hasta este tiempo antes del inicio. */
    public static final Duration STUDENT_CANCEL_NOTICE = Duration.ofHours(24);
    public static final int NOTE_MAX = 500;
    public static final int URL_MAX = 500;
    public static final String DEFAULT_CURRENCY = "EUR";

    public Booking {
        Objects.requireNonNull(id);
        Objects.requireNonNull(slotId);
        Objects.requireNonNull(studentId);
        Objects.requireNonNull(staffId);
        Objects.requireNonNull(status);
        Objects.requireNonNull(createdAt);
        Objects.requireNonNull(startsAt);
        Objects.requireNonNull(endsAt);
    }

    /** Reserva nueva a la espera de pago, con el precio que tiene ahora el perfil del profesor. */
    public static Booking pending(UUID id, Slot slot, UUID studentId, int priceCents, String note, Instant now) {
        return new Booking(id, slot.id(), studentId, slot.staffId(), BookingStatus.PENDING_PAYMENT, priceCents,
                DEFAULT_CURRENCY, null, cleanNote(note), now, null, slot.startsAt(), slot.endsAt());
    }

    /** Instante antes del cual una reserva sin pagar ya ha superado la ventana de pago. */
    public static Instant unpaidCutoff(Instant now) {
        return now.minus(PAYMENT_WINDOW);
    }

    public boolean isParty(UUID userId) {
        return studentId.equals(userId) || staffId.equals(userId);
    }

    public boolean paymentWindowExpired(Instant now) {
        return status == BookingStatus.PENDING_PAYMENT && createdAt.isBefore(unpaidCutoff(now));
    }

    /**
     * Comprueba que {@code actor} puede cancelarla ahora. El profesor y el administrador, siempre; la alumna, si no
     * está pagada, o si faltan al menos 24 horas para el inicio.
     */
    public void requireCancellableBy(UUID actorId, boolean admin, Instant now) {
        if (status != BookingStatus.PENDING_PAYMENT && status != BookingStatus.CONFIRMED) {
            throw new BookingConflictException("La reserva ya no se puede cancelar");
        }
        boolean byStudent = studentId.equals(actorId) && !admin;
        if (byStudent && status == BookingStatus.CONFIRMED && now.isAfter(startsAt.minus(STUDENT_CANCEL_NOTICE))) {
            throw new BookingRuleException("Solo puedes cancelar hasta 24 horas antes del inicio");
        }
    }

    /** Solo una reserva confirmada y ya iniciada se puede dar por completada o por ausencia. */
    public void requireResolvable(Instant now) {
        if (status != BookingStatus.CONFIRMED) {
            throw new BookingConflictException("Solo se puede resolver una reserva confirmada");
        }
        if (now.isBefore(startsAt)) {
            throw new BookingRuleException("La sesión aún no ha empezado");
        }
    }

    public void requireMeetingUrlEditable() {
        if (status != BookingStatus.PENDING_PAYMENT && status != BookingStatus.CONFIRMED) {
            throw new BookingConflictException("Ya no se puede cambiar el enlace de esta reserva");
        }
    }

    /** Nota de la alumna: vacía = ninguna; como mucho {@value #NOTE_MAX} caracteres. */
    public static String cleanNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String clean = note.strip();
        if (clean.length() > NOTE_MAX) {
            throw new InvalidBookingDataException("La nota admite hasta " + NOTE_MAX + " caracteres");
        }
        return clean;
    }

    /** Enlace de la videollamada: solo https, con servidor y de longitud razonable. */
    public static String validMeetingUrl(String url) {
        if (url == null || url.isBlank() || url.length() > URL_MAX) {
            throw new InvalidBookingDataException("El enlace es obligatorio y admite hasta " + URL_MAX + " caracteres");
        }
        String clean = url.strip();
        try {
            URI uri = new URI(clean);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                throw new InvalidBookingDataException("El enlace debe ser una dirección https");
            }
        } catch (java.net.URISyntaxException e) {
            throw new InvalidBookingDataException("El enlace no es una dirección válida");
        }
        return clean;
    }
}
