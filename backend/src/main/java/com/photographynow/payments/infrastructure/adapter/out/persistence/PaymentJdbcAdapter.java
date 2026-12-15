package com.photographynow.payments.infrastructure.adapter.out.persistence;

import com.photographynow.payments.application.Paging;
import com.photographynow.payments.application.port.out.PaymentPort;
import com.photographynow.payments.domain.Payment;
import com.photographynow.payments.domain.PaymentStatus;
import com.photographynow.payments.domain.Provider;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Pagos en SQL puro: los cambios de estado son UPDATE condicionales y se mira cuántas filas afectaron. */
@Component
class PaymentJdbcAdapter implements PaymentPort {

    private static final String COLUMNS = "id, user_id, booking_id, amount_cents, currency, status, provider, "
            + "provider_payment_id, created_at";

    private final JdbcClient jdbc;

    PaymentJdbcAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insert(Payment p) {
        jdbc.sql("INSERT INTO payments(id, user_id, booking_id, amount_cents, currency, status, provider, "
                        + "provider_payment_id, created_at) "
                        + "VALUES (:id, :user, :booking, :amount, :currency, :status, :provider, :providerId, :createdAt)")
                .param("id", p.id()).param("user", p.userId()).param("booking", p.bookingId())
                .param("amount", p.amountCents()).param("currency", p.currency()).param("status", p.status().name())
                .param("provider", p.provider().name()).param("providerId", p.providerPaymentId(), Types.VARCHAR)
                .param("createdAt", p.createdAt().atOffset(ZoneOffset.UTC))
                .update();
    }

    @Override
    public Optional<Payment> find(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM payments WHERE id = :id").param("id", id)
                .query(PaymentJdbcAdapter::map).optional();
    }

    @Override
    public List<Payment> findByUser(UUID userId, Paging paging) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM payments WHERE user_id = :user "
                        + "ORDER BY created_at DESC, id LIMIT :size OFFSET :offset")
                .param("user", userId).param("size", paging.size()).param("offset", paging.offset())
                .query(PaymentJdbcAdapter::map).list();
    }

    @Override
    public boolean markSucceeded(UUID id, String providerPaymentId) {
        return jdbc.sql("UPDATE payments SET status = 'SUCCEEDED', provider_payment_id = :pid "
                        + "WHERE id = :id AND status = 'PENDING' "
                        + "AND (CAST(:pid AS varchar) IS NULL OR NOT EXISTS (SELECT 1 FROM payments o "
                        + "     WHERE o.provider = payments.provider AND o.provider_payment_id = :pid AND o.id <> payments.id))")
                .param("pid", providerPaymentId, Types.VARCHAR).param("id", id).update() == 1;
    }

    @Override
    public boolean transition(UUID id, PaymentStatus from, PaymentStatus to) {
        return jdbc.sql("UPDATE payments SET status = :to WHERE id = :id AND status = :from")
                .param("to", to.name()).param("id", id).param("from", from.name()).update() == 1;
    }

    @Override
    public boolean refundSucceededOfBooking(UUID bookingId) {
        return jdbc.sql("UPDATE payments SET status = 'REFUNDED' WHERE booking_id = :booking AND status = 'SUCCEEDED'")
                .param("booking", bookingId).update() > 0;
    }

    private static Payment map(ResultSet rs, int rowNum) throws SQLException {
        OffsetDateTime created = rs.getObject("created_at", OffsetDateTime.class);
        return new Payment(rs.getObject("id", UUID.class), rs.getObject("user_id", UUID.class),
                rs.getObject("booking_id", UUID.class), rs.getInt("amount_cents"), rs.getString("currency"),
                PaymentStatus.valueOf(rs.getString("status")), Provider.valueOf(rs.getString("provider")),
                rs.getString("provider_payment_id"), created.toInstant());
    }
}
