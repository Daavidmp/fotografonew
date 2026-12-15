package com.photographynow.bookings.infrastructure.adapter.out.persistence;

import com.photographynow.bookings.application.Paging;
import com.photographynow.bookings.application.port.out.BookingPort;
import com.photographynow.bookings.domain.Booking;
import com.photographynow.bookings.domain.BookingStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Reservas en SQL puro. Todos los cambios de estado son UPDATE condicionales sobre el estado esperado: si otra
 * petición se adelantó (un pago, una cancelación), no afectan a ninguna fila y quien llama se entera.
 *
 * <p>La tabla {@code bookings} admite una sola reserva por hueco ({@code slot_id} único). Por eso, al cancelar, el
 * hueco reservado se anula y se crea otro libre con el mismo horario (la restricción de exclusión ignora los anulados).
 * Los tres pasos van en la transacción del servicio que llama.
 */
@Component
class BookingJdbcAdapter implements BookingPort {

    private static final String SELECT = "SELECT b.id, b.slot_id, b.student_id, s.staff_id, b.status, b.price_cents, "
            + "b.currency, b.meeting_url, b.student_note, b.created_at, b.cancelled_at, s.starts_at, s.ends_at "
            + "FROM bookings b JOIN availability_slots s ON s.id = b.slot_id ";

    private final JdbcClient jdbc;

    BookingJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insert(Booking booking) {
        jdbc.sql("INSERT INTO bookings(id, slot_id, student_id, status, price_cents, currency, student_note, created_at) "
                        + "VALUES (:id, :slot, :student, :status, :price, :currency, :note, :createdAt)")
                .param("id", booking.id()).param("slot", booking.slotId()).param("student", booking.studentId())
                .param("status", booking.status().name()).param("price", booking.priceCents())
                .param("currency", booking.currency()).param("note", booking.note(), Types.VARCHAR)
                .param("createdAt", Sql.ts(booking.createdAt()))
                .update();
    }

    @Override
    public Optional<Booking> find(UUID id) {
        return jdbc.sql(SELECT + "WHERE b.id = :id").param("id", id).query(BookingJdbcAdapter::map).optional();
    }

    @Override
    public List<Booking> findByStudent(UUID studentId, Paging paging) {
        return jdbc.sql(SELECT + "WHERE b.student_id = :user ORDER BY b.created_at DESC, b.id LIMIT :size OFFSET :offset")
                .param("user", studentId).param("size", paging.size()).param("offset", paging.offset())
                .query(BookingJdbcAdapter::map).list();
    }

    @Override
    public List<Booking> findByStaff(UUID staffId, Paging paging) {
        return jdbc.sql(SELECT + "WHERE s.staff_id = :user ORDER BY s.starts_at DESC, b.id LIMIT :size OFFSET :offset")
                .param("user", staffId).param("size", paging.size()).param("offset", paging.offset())
                .query(BookingJdbcAdapter::map).list();
    }

    @Override
    public boolean transition(UUID id, BookingStatus from, BookingStatus to) {
        return jdbc.sql("UPDATE bookings SET status = :to WHERE id = :id AND status = :from")
                .param("to", to.name()).param("id", id).param("from", from.name()).update() == 1;
    }

    @Override
    public boolean setMeetingUrl(UUID id, String url) {
        return jdbc.sql("UPDATE bookings SET meeting_url = :url WHERE id = :id AND status IN ('PENDING_PAYMENT', 'CONFIRMED')")
                .param("url", url).param("id", id).update() == 1;
    }

    @Override
    public boolean cancel(UUID id, BookingStatus expected, Instant now) {
        List<UUID> slotIds = jdbc.sql("UPDATE bookings SET status = 'CANCELLED', cancelled_at = :now "
                        + "WHERE id = :id AND status = :expected RETURNING slot_id")
                .param("now", Sql.ts(now)).param("id", id).param("expected", expected.name())
                .query((rs, n) -> rs.getObject(1, UUID.class)).list();
        reopenSlots(slotIds, now);
        return !slotIds.isEmpty();
    }

    @Override
    public int cancelUnpaid(Instant createdBefore, Instant now) {
        List<UUID> slotIds = jdbc.sql("UPDATE bookings SET status = 'CANCELLED', cancelled_at = :now "
                        + "WHERE status = 'PENDING_PAYMENT' AND created_at < :before RETURNING slot_id")
                .param("now", Sql.ts(now)).param("before", Sql.ts(createdBefore))
                .query((rs, n) -> rs.getObject(1, UUID.class)).list();
        reopenSlots(slotIds, now);
        return slotIds.size();
    }

    /** Anula los huecos reservados y crea uno libre idéntico por cada uno que todavía no haya empezado. */
    private void reopenSlots(List<UUID> slotIds, Instant now) {
        if (slotIds.isEmpty()) {
            return;
        }
        jdbc.sql("UPDATE availability_slots SET status = 'CANCELLED' WHERE id IN (:ids) AND status = 'BOOKED'")
                .param("ids", slotIds).update();
        jdbc.sql("INSERT INTO availability_slots(staff_id, starts_at, ends_at) "
                        + "SELECT staff_id, starts_at, ends_at FROM availability_slots WHERE id IN (:ids) AND starts_at > :now")
                .param("ids", slotIds).param("now", Sql.ts(now)).update();
    }

    private static Booking map(ResultSet rs, int rowNum) throws SQLException {
        return new Booking(rs.getObject("id", UUID.class), rs.getObject("slot_id", UUID.class),
                rs.getObject("student_id", UUID.class), rs.getObject("staff_id", UUID.class),
                BookingStatus.valueOf(rs.getString("status")), rs.getInt("price_cents"), rs.getString("currency"),
                rs.getString("meeting_url"), rs.getString("student_note"), Sql.instant(rs, "created_at"),
                Sql.instant(rs, "cancelled_at"), Sql.instant(rs, "starts_at"), Sql.instant(rs, "ends_at"));
    }
}
