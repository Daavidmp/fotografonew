package com.photographynow.bookings.infrastructure.adapter.out.persistence;

import com.photographynow.bookings.application.MySlotView;
import com.photographynow.bookings.application.port.out.SlotPort;
import com.photographynow.bookings.domain.BookingConflictException;
import com.photographynow.bookings.domain.BookingStatus;
import com.photographynow.bookings.domain.Slot;
import com.photographynow.bookings.domain.SlotStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Huecos en SQL puro: las operaciones críticas son UPDATE condicionales (se mira cuántas filas afectaron) y el solape
 * lo impide la restricción de exclusión de la tabla, no el código.
 */
@Component
class SlotJdbcAdapter implements SlotPort {

    private static final String COLUMNS = "id, staff_id, starts_at, ends_at, status";

    private final JdbcClient jdbc;

    SlotJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insertAll(List<Slot> slots) {
        for (Slot slot : slots) {
            try {
                jdbc.sql("INSERT INTO availability_slots(id, staff_id, starts_at, ends_at, status) "
                                + "VALUES (:id, :staff, :starts, :ends, 'OPEN')")
                        .param("id", slot.id()).param("staff", slot.staffId())
                        .param("starts", Sql.ts(slot.startsAt())).param("ends", Sql.ts(slot.endsAt()))
                        .update();
            } catch (DataAccessException e) {
                if (Sql.hasSqlState(e, Sql.EXCLUSION_VIOLATION)) {
                    throw new BookingConflictException("Algún hueco se solapa con otro que ya tienes");
                }
                throw e;
            }
        }
    }

    @Override
    public Optional<Slot> find(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM availability_slots WHERE id = :id")
                .param("id", id).query(SlotJdbcAdapter::map).optional();
    }

    @Override
    public List<Slot> findOpenFuture(UUID staffId, Instant now, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM availability_slots "
                        + "WHERE staff_id = :staff AND status = 'OPEN' AND starts_at > :now "
                        + "ORDER BY starts_at, id LIMIT :limit")
                .param("staff", staffId).param("now", Sql.ts(now)).param("limit", limit)
                .query(SlotJdbcAdapter::map).list();
    }

    @Override
    public List<MySlotView> findUpcomingOfStaff(UUID staffId, Instant now, int limit) {
        return jdbc.sql("SELECT s.id, s.starts_at, s.ends_at, s.status, b.id AS booking_id, b.status AS booking_status "
                        + "FROM availability_slots s LEFT JOIN bookings b ON b.slot_id = s.id "
                        + "WHERE s.staff_id = :staff AND s.starts_at > :now AND s.status <> 'CANCELLED' "
                        + "ORDER BY s.starts_at, s.id LIMIT :limit")
                .param("staff", staffId).param("now", Sql.ts(now)).param("limit", limit)
                .query((rs, n) -> {
                    String bookingStatus = rs.getString("booking_status");
                    return new MySlotView(rs.getObject("id", UUID.class), Sql.instant(rs, "starts_at"),
                            Sql.instant(rs, "ends_at"), SlotStatus.valueOf(rs.getString("status")),
                            rs.getObject("booking_id", UUID.class),
                            bookingStatus == null ? null : BookingStatus.valueOf(bookingStatus));
                }).list();
    }

    @Override
    public boolean cancelIfOpen(UUID id, UUID staffId) {
        return jdbc.sql("UPDATE availability_slots SET status = 'CANCELLED' "
                        + "WHERE id = :id AND staff_id = :staff AND status = 'OPEN'")
                .param("id", id).param("staff", staffId).update() == 1;
    }

    @Override
    public boolean markBooked(UUID id, Instant now) {
        return jdbc.sql("UPDATE availability_slots SET status = 'BOOKED' "
                        + "WHERE id = :id AND status = 'OPEN' AND starts_at > :now")
                .param("id", id).param("now", Sql.ts(now)).update() == 1;
    }

    private static Slot map(ResultSet rs, int rowNum) throws SQLException {
        return new Slot(rs.getObject("id", UUID.class), rs.getObject("staff_id", UUID.class),
                Sql.instant(rs, "starts_at"), Sql.instant(rs, "ends_at"), SlotStatus.valueOf(rs.getString("status")));
    }
}
